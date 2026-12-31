package org.firstinspires.ftc.teamcode.subsystems;

import com.acmerobotics.dashboard.config.Config;

@Config
public class TurretConfig {

    public static final double CELL_MID_MIN_X = 46.77, CELL_MID_MAX_X = 70.98;
    public static final double CELL_AIM_MID_X = 57.73, CELL_AIM_MID_Y = 52.91;
    public static double TPR = 8192;

    public static double GEAR_RATIO = 66.0 / 38.0;
    public static double ENCODER_SIGN = 1;
    public static boolean MOTOR_REVERSED = true;

    public static double THRESHOLD = 1;

    public static double kP = 0.011;
    public static double kI = 0;
    public static double kD = 0.0002;
    public static double kF = 0.086;

    public static double kOmega = 0.045;


    public static double ROTATION_OFFSET = 0;
    public static double MOUNT_OFFSET_X = -3.66;
    public static double MOUNT_OFFSET_Y = 0;

    public static double TUNED_VOLTAGE = 13;

    public static double OVERLAP_DEG = 7;

    public static double GOAL_X = 57.6, GOAL_Y = 53.66;

    public static double MAX_RIGHT_DEG = 180;
    public static double MAX_LEFT_DEG  = 205;

    public static double AIM_SHIFT_MAX_IN = 0;
    public static double AIM_SHIFT_RANGE_IN = 40;
    public static double AIM_SHIFT_SIGN = 1;



    public static double TOF_SEC = 0.7;
    public static boolean sotmOn = false;

    // btw reyansh the cell low y means the cell which has the lower y value on the pedro visalzer (

    public static final double CELL_HIGH_Y = 89.67, CELL_LOW_Y = 51.43;
    public static final double CELL_SWITCH_Y = 72, CELL_HYST = 2;

    public static final double CELL_AIM_ALT_Y = 61.61, CELL_AIM_ALT_X = 65.25;

    public static final double CELL_AIM_OTHER_ALT_X = 49.75, CELL_AIM_OTHER_ALT_Y=56.75;

    // ---- Per-angle feed-forward table (-180 deg to +180 deg, 5 deg step) ----
    public static final int FF_TABLE_STEP_DEG = 5;
    public static boolean USE_ANGLE_FF = true;
    public static double[] FF_TABLE = {
            0.128, 0.131, 0.144, 0.108, 0.121, 0.105, 0.127, 0.130, 0.127, 0.162, 0.131, 0.157, 0.154, 0.101, 0.115, 0.126, 0.149, 0.148, 0.161, 0.147, 0.164, 0.190, 0.129, 0.138, 0.158, 0.135, 0.149, 0.164, 0.168, 0.194, 0.158, 0.200, 0.191, 0.223, 0.132, 0.112, 0.136, 0.198, 0.192, 0.184, 0.175, 0.182, 0.175, 0.189, 0.184, 0.233, 0.181, 0.191, 0.160, 0.154, 0.154, 0.138, 0.178, 0.124, 0.113, 0.124, 0.122, 0.150, 0.150, 0.147, 0.168, 0.149, 0.206, 0.189, 0.144, 0.139, 0.164, 0.157, 0.161, 0.167, 0.182, 0.202, 0.193,  // 180 deg
    };

}