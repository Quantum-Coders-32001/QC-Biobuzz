package org.firstinspires.ftc.teamcode.subsystems;


import com.acmerobotics.dashboard.config.Config;

@Config
public class TurretConfig {

    public static final double CELL_MID_MIN_X = 0, CELL_MID_MAX_X = 94.75;
    public static double CELL_AIM_MID_X = 56, CELL_AIM_MID_Y = 52.91;
    public static double TPR = 8192;

    public static double GEAR_RATIO = 66.0 / 38.0;
    public static double ENCODER_SIGN = 1;
    public static boolean MOTOR_REVERSED = true;

    public static double THRESHOLD = 1;

    public static double kP = 0.014;
    public static double kI = 0;
    public static double kD = 0.0008;
    public static double kF = 0.086;

    public static double kOmega = 0.045;


    public static double ROTATION_OFFSET = 0;
    public static double MOUNT_OFFSET_X = -3.66;
    public static double MOUNT_OFFSET_Y = 0;

    public static double TUNED_VOLTAGE = 13;

    public static double OVERLAP_DEG = 7;

    public static double GOAL_X = 57.6, GOAL_Y = 53.66;

    public static double MAX_RIGHT_DEG = 180;
    public static double MAX_LEFT_DEG = 205;

    public static double AIM_SHIFT_MAX_IN = 0;
    public static double AIM_SHIFT_RANGE_IN = 40;
    public static double AIM_SHIFT_SIGN = 1;


    public static double TOF_SEC = 0.7;
    public static boolean sotmOn = false;

    // btw reyansh the cell low y means the cell which has the lower y value on the pedro visalzer (

    public static final double CELL_HIGH_Y = 89.67, CELL_LOW_Y = 51.43;
    public static final double CELL_SWITCH_Y = 72, CELL_HYST = 2;

    public static final double CELL_AIM_ALT_Y = 61.61, CELL_AIM_ALT_X = 65.25;

    public static final double CELL_AIM_OTHER_ALT_X = 49.75, CELL_AIM_OTHER_ALT_Y = 56.75;

    // ---- Per-angle feed-forward table (-180 deg to +180 deg, 5 deg step) ----
    public static final int FF_TABLE_STEP_DEG = 5;
    public static boolean USE_ANGLE_FF = true;
    public static double[] FF_TABLE = {
            0.097, 0.105, 0.127, 0.112, 0.116, 0.096,  // -180 deg
            0.116, 0.118, 0.127, 0.150, 0.140, 0.140,  // -150 deg
            0.099, 0.107, 0.098, 0.170, 0.178, 0.202,  // -120 deg
            0.246, 0.286, 0.320, 0.298, 0.314, 0.118,  // -90 deg
            0.122, 0.136, 0.144, 0.132, 0.175, 0.195,  // -60 deg
            0.155, 0.187, 0.178, 0.169, 0.118, 0.120,  // -30 deg
            0.161, 0.173, 0.201, 0.252, 0.267, 0.288,  // 0 deg
            0.325, 0.185, 0.212, 0.259, 0.284, 0.265,  // 30 deg
            0.201, 0.153, 0.187, 0.177, 0.210, 0.246,  // 60 deg
            0.113, 0.118, 0.117, 0.151, 0.195, 0.239,  // 90 deg
            0.252, 0.264, 0.301, 0.292, 0.264, 0.158,  // 120 deg
            0.179, 0.199, 0.176, 0.212, 0.221, 0.203,  // 150 deg
            0.255  // 180 deg};

    };
}