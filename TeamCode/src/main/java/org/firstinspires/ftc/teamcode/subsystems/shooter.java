package org.firstinspires.ftc.teamcode.subsystems;

import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.sequential;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;



public class shooter {
    public static double SLOPE = 7.75588;
    public static double INTERCEPT = 1618.00366;


    public static double velocity = 2100;

    public static double maxThreshold = 15;

    public static double minThreshold = -15;

    private double currentVelocity;

    private boolean isReady;


    private final DcMotorEx shooter;

    private final Servo gate;

    public shooter(DcMotorEx motor, Servo gate) {
        this.shooter = motor;
        this.gate = gate;
    }

    private void shooterControl(Pose pose) {

        velocity = SLOPE * distance + INTERCEPT;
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

    public void updateManual(double targetVelocity) {
        velocity = targetVelocity;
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
