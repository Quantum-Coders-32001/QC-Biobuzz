package org.firstinspires.ftc.teamcode.autos;

import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands;
import org.firstinspires.ftc.teamcode.subsystems.robot;

import dev.anygeneric.blazeftc.BlazeDummyPlug;
import dev.anygeneric.blazeftc.Hub;
import dev.anygeneric.blazeftc_pedro.Pedro3SingleDataLocalizer;
@Autonomous(name = "misery autonomous ")
public class ThreeTipAuto extends robot {

    private ivyCommands bobot;

    private Follower follower;

    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(31.6396, 5.8962, 180);
    private final Pose intakeGarden = poseFactory.of(9, 5.8962, 180);
    private final Pose goTo1stFlowerStart = poseFactory.of(9, 5.8962, 180);
    private final Pose goTo1stFlower = poseFactory.of(46.75, 118.75, 90);
    private final Pose goTo1stFlowerControl1 = poseFactory.of(32.1175, 98.9623, 0);
    private final Pose intake1stFlowerStart = poseFactory.of(46.75, 118.75, 90);
    private final Pose intake1stFlower = poseFactory.of(46.75, 127.75, 90);
    private final Pose goToPreloadStart = poseFactory.of(46.75, 127.75, 90);
    private final Pose goToPreload = poseFactory.of(8.7681, 100.6384, 180);
    private final Pose goToPreloadControl1 = poseFactory.of(49.6331, 104.4063, 0);
    private final Pose goToShootStart = poseFactory.of(8.7681, 100.6384, 180);
    private final Pose goToShoot = poseFactory.of(28.2762, 34.8604, 160);
    private final Pose goToShootControl1 = poseFactory.of(48.9637, 115.4029, 0);
    private final Pose goTo2ndFlowerStart = poseFactory.of(28.2762, 34.8604, 160);
    private final Pose goTo2ndFlower = poseFactory.of(15.0251, 46.7249, 180);
    private final Pose goToShoot2Start = poseFactory.of(15.0251, 46.7249, 180);
    private final Pose goToShoot2 = poseFactory.of(32.1834, 27.2777, -90);
    private final Pose parkStart = poseFactory.of(32.1834, 27.2777, -90);
    private final Pose park = poseFactory.of(7.5154, 89.7342, 270);

    public Path intakeGarden() {
        return Paths.line(start, intakeGarden).linear(start, intakeGarden);
    }

    public Path goTo1stFlower() {
        return Paths.curve(goTo1stFlowerStart, goTo1stFlowerControl1, goTo1stFlower).linear(goTo1stFlowerStart, goTo1stFlower);
    }

    public Path intake1stFlower() {
        return Paths.line(intake1stFlowerStart, intake1stFlower).linear(intake1stFlowerStart, intake1stFlower);
    }

    public Path goToPreload() {
        return Paths.curve(goToPreloadStart, goToPreloadControl1, goToPreload).linear(goToPreloadStart, goToPreload);
    }

    public Path goToShoot() {
        return Paths.curve(goToShootStart, goToShootControl1, goToShoot).linear(goToShootStart, goToShoot);
    }

    public Path goTo2ndFlower() {
        return Paths.line(goTo2ndFlowerStart, goTo2ndFlower).linear(goTo2ndFlowerStart, goTo2ndFlower);
    }

    public Path goToShoot2() {
        return Paths.line(goToShoot2Start, goToShoot2).linear(goToShoot2Start, goToShoot2);
    }

    public Path park() {
        return Paths.line(parkStart, park).linear(parkStart, park);
    }

    @Override
    public void init() {
        BlazeDummyPlug.initializeBlazeFTC(hardwareMap);
        BlazeDummyPlug.engageMotorAccel(hardwareMap);
        BlazeDummyPlug.engageServoAccel(hardwareMap);
        initBotinAuto();
        bobot = new ivyCommands(shooterSubsystem, gate, transferL,transferR);
        follower = Constants.create(hardwareMap);

        Pedro3SingleDataLocalizer.setupPinpoint(follower, () -> {
            follower.update();
        });
        follower.setPose(start);
        BlazeDummyPlug.engageBulkReadAcceleration(
                hardwareMap,
                Hub.ExHub,
                1,
                () -> {
                    return kotlin.Unit.INSTANCE;
                }
        );
        turret.setAlliance(Turret.Alliance.RED, ll);
        Scheduler.reset();
        follower.setPose(start);
    }

    @Override
    public void start() {
        BlazeDummyPlug.INSTANCE.run(0);
        schedule(autoRoutine());
    }

    @Override
    public void loop() {
        turret.update(follower);
        shooterSubsystem.update(follower.pose(), turret);
    }

    @Override
    public void stop() {
        BlazeDummyPlug.closeBlazeFTC();
    }

    private Command autoRoutine() {
        return sequential(
                bobot.shoot(),
                sequential(
                        follow(follower, intakeGarden()),
                        bobot.intake(1000)
                ),
                follow(follower, goTo1stFlower()),
                follow(follower, intake1stFlower()),
                follow(follower, goToPreload()),
                follow(follower, goToShoot()),
                follow(follower, goTo2ndFlower()),
                follow(follower, goToShoot2()),
                follow(follower, park())
        );
    }

}
