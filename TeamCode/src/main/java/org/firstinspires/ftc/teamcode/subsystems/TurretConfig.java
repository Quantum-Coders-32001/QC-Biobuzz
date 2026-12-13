package org.firstinspires.ftc.teamcode.subsystems;

/** Tunable constants. Plain public statics, so they work with Panels, FTC Dashboard, or nothing. */
public class TurretConfig {

    // ── Encoder / gearing

    public static double TPR = 8192;

    public static double GEAR_RATIO = 66.0 / 38.0;
    /** Flip to -1 if the encoder counts opposite to the turret's positive direction. */
    public static double ENCODER_SIGN = 1;
    /** Flip if the motor drives the turret the wrong way relative to the encoder. */
    public static boolean MOTOR_REVERSED = true;

    // ── Control ────────────────────────────────────────────────────────────────
    /** Error (deg) under which isBusy() returns false. */
    public static double THRESHOLD = 1;
    /** Target jumps larger than 360 - this (deg) are treated as a wrap across the 0/360 seam. */
    public static double SEAM_HYSTERESIS = 10;

    public static double kP = 0.0238;
    public static double kI = 0.0;
    public static double kD = 0.00162;
    /** Static friction term, applied as sign(error) * kF. */
    public static double kF = 0.017;

    // ── Geometry ───────────────────────────────────────────────────────────────
    /** Mounting offset (deg) between turret encoder zero and robot forward. Their value is -90; measure on your robot. */
    public static double ROTATION_OFFSET = -90;
    /** Turret pivot offset from robot center, in robot frame (same length units as your pose). X forward, Y left. */
    public static double MOUNT_OFFSET_X = -1.35826762;
    public static double MOUNT_OFFSET_Y = 0;
}