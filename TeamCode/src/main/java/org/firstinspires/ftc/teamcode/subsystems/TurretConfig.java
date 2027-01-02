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

    public static double kP = 0.011;
    public static double kI = 0;
    public static double kD = 0.0006;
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
            0.114, 0.123, 0.149, 0.132, 0.137, 0.113, 0.137, 0.139, 0.149, 0.177, 0.165, 0.165, 0.117, 0.126, 0.115, 0.200, 0.210, 0.238, 0.289, 0.336, 0.377, 0.351, 0.369, 0.139, 0.144, 0.160, 0.169, 0.155, 0.206, 0.229, 0.182, 0.220, 0.209, 0.199, 0.139, 0.141, 0.189, 0.203, 0.236, 0.296, 0.314, 0.339, 0.382, 0.218, 0.249, 0.305, 0.334, 0.312, 0.236, 0.180, 0.220, 0.208, 0.247, 0.290, 0.133, 0.139, 0.138, 0.178, 0.229, 0.281, 0.297, 0.311, 0.354, 0.343, 0.311, 0.186, 0.211, 0.234, 0.207, 0.250, 0.260, 0.239, 0.300,
    };
}