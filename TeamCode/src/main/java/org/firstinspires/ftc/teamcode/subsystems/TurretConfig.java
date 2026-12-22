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

    public static double MAX_RIGHT_DEG = 180;
    public static double MAX_LEFT_DEG  = 205;

    public static double AIM_SHIFT_MAX_IN = 0;
    public static double AIM_SHIFT_RANGE_IN = 40;
    public static double AIM_SHIFT_SIGN = 1;



    public static double TOF_SEC = 0.5;
    private boolean sotmOn = false;

    // btw reyansh the cell low y means the cell which has the lower y value on the pedro visalzer (

    public static final double BLUE_CELL_X = 84, RED_CELL_X = 57.6;
    public static final double CELL_HIGH_Y = 89.67, CELL_LOW_Y = 51.43;
    public static final double CELL_SWITCH_Y = 72, CELL_HYST = 2;

    public static final double CELL_AIM_ALT_Y = 56.96, CELL_AIM_ALT_X = 57.55;

    public static final double CELL_AIM_OTHER_ALT_X = 57.55, CELL_AIM_OTHER_ALT_Y=56.96;

    // ---- Per-angle feed-forward table (-180 deg to +180 deg, 5 deg step) ----
    public static final int FF_TABLE_STEP_DEG = 5;
    public static boolean USE_ANGLE_FF = true;
    public static double[] FF_TABLE = {
            0.104, 0.111, 0.118, 0.134, 0.141, 0.138,  // -180 deg
            0.134, 0.122, 0.132, 0.142, 0.159, 0.156,  // -150 deg
            0.135, 0.122, 0.120, 0.130, 0.146, 0.136,  // -120 deg
            0.129, 0.123, 0.138, 0.148, 0.143, 0.141,  // -90 deg
            0.142, 0.139, 0.146, 0.160, 0.175, 0.170,  // -60 deg
            0.162, 0.174, 0.184, 0.181, 0.154, 0.135,  // -30 deg
            0.146, 0.165, 0.192, 0.182, 0.185, 0.188,  // 0 deg
            0.193, 0.187, 0.178, 0.184, 0.189, 0.192,  // 30 deg
            0.187, 0.184, 0.174, 0.180, 0.184, 0.175,  // 60 deg
            0.146, 0.121, 0.115, 0.133, 0.152, 0.155,  // 90 deg
            0.146, 0.137, 0.139, 0.135, 0.127, 0.121,  // 120 deg
            0.117, 0.114, 0.118, 0.120, 0.124, 0.116,  // 150 deg
            0.115  // 180 deg
    };

}