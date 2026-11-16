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
public class TwoTipPark extends OpMode {


    public double down = 0;


    public double up = 0.7;
    private Follower follower; // Add this


    private ivyCommands robot;






    private final PoseFactory poseFactory = PoseFactory.degrees();


    private final Pose start = poseFactory.of(54, 8.9704, -90);
    private final Pose movetoShoot = poseFactory.of(58.7738, 8.9704, -90);
    private final Pose goToflowerIntake = poseFactory.of(16, 44.8, 180);
    private final Pose goToflowerIntakeControl1 = poseFactory.of(52.1, 40.43, 0);
    private final Pose gotoShoot2 = poseFactory.of(58.3, 125.1, 90);
    private final Pose goToflower2 = poseFactory.of(46.71, 123, 90);
    private final Pose goToflowerIntakeControl2 = poseFactory.of(52.45, 90.17, 0);
    private final Pose parkyblarky = poseFactory.of(16.6, 93.5, 90);
    private final Pose parkcontrol = poseFactory.of(28.0231, 99.9826, 0);
    private final Pose goTo2ndFlowerStart = poseFactory.of(43.62, 103.99, 99);
    private final Pose goTo2ndFlower = poseFactory.of(14.34, 46.88, 180);
    private final Pose goTo2ndFlowerControl1 = poseFactory.of(24.7865, 101.1632, 0);
    private final Pose shoot2ndFlowerStart = poseFactory.of(14.34, 46.88, 180);
    private final Pose shoot2ndFlower = poseFactory.of(30.8448, 23.3163, 230);




    public Path movetoShoot() {
        return Paths.line(start, movetoShoot).linear(start, movetoShoot);
    }


    public Path gotoflower1() {
        return Paths.curve(movetoShoot,goToflowerIntakeControl1, goToflowerIntake).linear(movetoShoot,goToflowerIntake);
    }


    public Path gotoshoot2() {
        return Paths.line(goToflowerIntake,gotoShoot2).linear(goToflowerIntake,gotoShoot2);
    }

    public Path goTo2ndFlower() {
        return Paths.curve(gotoShoot2, goToflowerIntakeControl2, goToflower2).linear(gotoShoot2, goToflower2);
    }


    public Path gotoshoot3() {
        return Paths.curve(goToflower2, goToflowerIntakeControl2, gotoShoot2).linear(goToflower2, gotoShoot2);
    }


    public Path park() {
        return Paths.curve(gotoShoot2,parkcontrol, parkyblarky).tangent();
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
        // The whole routine is the deadline: spinUp(1450) runs alongside it from the first
        // instruction until the last path finishes, so the shooter holds 1450 the entire auto.
        return deadline(
                sequential(
                        follow(follower,movetoShoot()),
                        robot.shoot(1450,2700,0.7),
                        robot.dropFlower(),
                        deadline(follow(follower, gotoflower1()), robot.intake(1000000)),
                        deadline(robot.pause(3000), robot.spinUp(1450)),
                        deadline(follow(follower, gotoshoot2()), robot.pullUpFlower()),
                        robot.shoot(1450,2700,0.7),
                        parallel(follow(follower,goTo2ndFlower()),robot.dropFlower()), robot.intake(3000),
                        parallel(follow(follower,gotoshoot3()), robot.pullUpFlower()),
                        robot.shoot(1450,2000,0.7),
                        deadline(follow(follower, park()))



                     /*  follow(follower, moveAcrossField()),
                       // robot.flower(),
                       robot.shoot(1800,1500,0.8),
                       // robot.flower(down),
                       parallel(follow(follower, goTo2ndFlower())),
                       robot.intake(3000),
                       parallel(follow(follower, shoot2ndFlower())),
                       robot.shoot(1800,700,0.8),
                       follow(follower, park())*/
                ),
                robot.spinUp(1450)
        );
    }
}