package org.firstinspires.ftc.teamcode.subsystems;

import com.acmerobotics.dashboard.config.Config;

@Config
public class TurretConfig {


    public static double TPR = 8192;

    public static double GEAR_RATIO = 66.0 / 38.0;
    public static double ENCODER_SIGN = 1;
    public static boolean MOTOR_REVERSED = true;

    public static double THRESHOLD = 1;

    public static double kP = 0.01;
    public static double kI = 0;
    public static double kD = 0.000;
    public static double kF = 0.086;


    public static double ROTATION_OFFSET = 0;
    public static double MOUNT_OFFSET_X = -3.66;
    public static double MOUNT_OFFSET_Y = 0;

    public static double TUNED_VOLTAGE = 13;

    public static double OVERLAP_DEG = 7;

    public static double GOAL_X = 57.6, GOAL_Y = 71.5;
    public static double AIM_SHIFT_MAX_IN = 4;
    public static double AIM_SHIFT_RANGE_IN = 40;
    public static double AIM_SHIFT_SIGN = 1;



    public static double TOF_SEC = 0.5;
    private boolean sotmOn = false;
}