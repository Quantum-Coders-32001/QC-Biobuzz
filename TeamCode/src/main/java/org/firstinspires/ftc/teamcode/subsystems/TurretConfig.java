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

    public static final double CELL_AIM_ALT_Y = 61.61, CELL_AIM_ALT_X = 67.25;

    public static final double CELL_AIM_OTHER_ALT_X = 46.75, CELL_AIM_OTHER_ALT_Y=58.75;

    // ---- Per-angle feed-forward table (-180 deg to +180 deg, 5 deg step) ----
    public static final int FF_TABLE_STEP_DEG = 5;
    public static boolean USE_ANGLE_FF = false;
    public static double[] FF_TABLE = {
            0.0, // -180 deg
            0.0, // -175 deg
            0.0, // -170 deg
            0.0, // -165 deg
            0.0, // -160 deg
            0.0, // -155 deg
            0.0, // -150 deg
            0.0, // -145 deg
            0.0, // -140 deg
            0.0, // -135 deg
            0.0, // -130 deg
            0.0, // -125 deg
            0.0, // -120 deg
            0.0, // -115 deg
            0.0, // -110 deg
            0.0, // -105 deg
            0.0, // -100 deg
            0.0, //  -95 deg
            0.0, //  -90 deg
            0.0, //  -85 deg
            0.0, //  -80 deg
            0.0, //  -75 deg
            0.0, //  -70 deg
            0.0, //  -65 deg
            0.0, //  -60 deg
            0.0, //  -55 deg
            0.0, //  -50 deg
            0.0, //  -45 deg
            0.0, //  -40 deg
            0.0, //  -35 deg
            0.0, //  -30 deg
            0.0, //  -25 deg
            0.0, //  -20 deg
            0.0, //  -15 deg
            0.0, //  -10 deg
            0.0, //   -5 deg
            0.0, //    0 deg
            0.0, //    5 deg
            0.0, //   10 deg
            0.0, //   15 deg
            0.0, //   20 deg
            0.0, //   25 deg
            0.0, //   30 deg
            0.0, //   35 deg
            0.0, //   40 deg
            0.0, //   45 deg
            0.0, //   50 deg
            0.0, //   55 deg
            0.0, //   60 deg
            0.0, //   65 deg
            0.0, //   70 deg
            0.0, //   75 deg
            0.0, //   80 deg
            0.0, //   85 deg
            0.0, //   90 deg
            0.0, //   95 deg
            0.0, //  100 deg
            0.0, //  105 deg
            0.0, //  110 deg
            0.0, //  115 deg
            0.0, //  120 deg
            0.0, //  125 deg
            0.0, //  130 deg
            0.0, //  135 deg
            0.0, //  140 deg
            0.0, //  145 deg
            0.0, //  150 deg
            0.0, //  155 deg
            0.0, //  160 deg
            0.0, //  165 deg
            0.0, //  170 deg
            0.0, //  175 deg
            0.0  //  180 deg
    };

}