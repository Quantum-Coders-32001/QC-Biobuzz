package org.firstinspires.ftc.teamcode.subsystems;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotorEx;

public class shooter {

    public static double SLOPE = 7.75588;
    public static double INTERCEPT = 1618.00366;


    public static double velocity = 2100;

    public static double maxThreshold = 15;

    public static double minThreshold = -15;

    private double currentVelocity;

    private boolean isReady;


    private final DcMotorEx shooter;

    public shooter(DcMotorEx motor) {
        this.shooter = motor;
    }

    private void shooterControl(Pose pose) {

        if (pose.y() < 46.75 || pose.y() > 94.75)  {
            velocity = SLOPE * distance + INTERCEPT;
        }
        else {
            velocity = 2050;
        }
        currentVelocity = shooter.getVelocity();

        if (currentVelocity>=velocity+minThreshold+5 && currentVelocity <= velocity + maxThreshold + 10) {
            isReady = true;
        }
        else {
            isReady=false;
        }



        if (currentVelocity < velocity + minThreshold) {
            shooter.setPower(1);
        } else if (currentVelocity > velocity + maxThreshold) {
            shooter.setPower(0.1);
        }
    }

    private double distance;

    public void update(Pose pose, Turret turret) {
        distance = Math.hypot(turret.getAimX() - pose.x(), turret.getAimY() - pose.y());
        shooterControl(pose);
    }

    public boolean isReady(){
        return isReady;
    }




}
