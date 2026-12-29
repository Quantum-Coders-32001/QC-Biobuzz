package org.firstinspires.ftc.teamcode.subsystems;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotorEx;

public class shooter {

    public static double velocity = 2100;

    public static double maxThreshold = 15;

    public static double minThreshold = -15;

    private double currentVelocity;


    private final DcMotorEx shooter;

    public shooter(DcMotorEx motor) {
        this.shooter = motor;
    }

    private void shooterControl(Pose pose) {

        if (pose.y() < 46.75 || pose.y() > 94.75)  {
            velocity = 0.12 * distance * distance + 8.5 * distance + 1500;
        }
        else {
            velocity = 2050;
        }


        currentVelocity = shooter.getVelocity();

        if (currentVelocity < velocity + minThreshold) {
            shooter.setPower(1);
        } else if (currentVelocity > velocity + maxThreshold) {
            shooter.setPower(0);
        }
    }

    private double distance;

    public void update(Pose pose) {
        calcDistance(pose);
        shooterControl(pose);
    }



    private void calcDistance(Pose pose) {
        double aimX;
        double aimY;

        if (pose.x() > 70.75) {
            aimX = TurretConfig.CELL_AIM_OTHER_ALT_X;
            aimY = TurretConfig.CELL_AIM_OTHER_ALT_Y;
        } else if (pose.x() < 34.75) {
            aimX = TurretConfig.CELL_AIM_ALT_X;
            aimY = TurretConfig.CELL_AIM_ALT_Y;
        } else {
            aimX = TurretConfig.GOAL_X;
            aimY = TurretConfig.GOAL_Y;
        }

        distance = Math.hypot(aimX - pose.x(), aimY - pose.y());
    }
}
