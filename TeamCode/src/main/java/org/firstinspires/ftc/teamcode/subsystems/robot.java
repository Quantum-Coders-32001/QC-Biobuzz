package org.firstinspires.ftc.teamcode.subsystems;


import static org.firstinspires.ftc.teamcode.subsystems.PinpointUtil.resetPosAndIMU;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;


@Config
public abstract class robot extends OpMode {

    public  DcMotor fl, fr, bl, br, transferL, transferR;
    public  DcMotorEx shooter;
    public  Servo rflwr, lflwr, gate;
    public  VoltageSensor voltageSensor;

    private LynxModule encoderHub;

    public  Turret turret;

    public  double gateClosedPos = 0.47;
    public  double gateOpenPos = 0.3;


    public double currentVoltage = 13;

    public static int AUTO = 1;

    public static int MANUAL = 67;

    public Limelight3A ll;


    public void initBot(int AUTO) {
        turret = new Turret(hardwareMap.get(DcMotorEx.class, "turret"), true);

        fl = hardwareMap.dcMotor.get("fl");
        bl = hardwareMap.dcMotor.get("bl");
        fr = hardwareMap.dcMotor.get("fr");
        br = hardwareMap.dcMotor.get("br");

        fl.setDirection(DcMotorSimple.Direction.FORWARD);
        bl.setDirection(DcMotorSimple.Direction.FORWARD);
        fr.setDirection(DcMotorSimple.Direction.REVERSE);
        br.setDirection(DcMotorSimple.Direction.REVERSE);

        fl.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        fr.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        bl.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        br.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);


        shooter = hardwareMap.get(DcMotorEx.class, "shooter");
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);


        transferL = hardwareMap.get(DcMotor.class, "lt");
        transferR = hardwareMap.get(DcMotor.class, "rt");
        transferL.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferR.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferL.setDirection(DcMotorSimple.Direction.REVERSE);
        transferR.setDirection(DcMotorSimple.Direction.FORWARD);
        transferL.setPower(0);
        transferR.setPower(0);

        gate = hardwareMap.get(Servo.class, "gate");
        gate.setPosition(gateClosedPos);


        rflwr = hardwareMap.get(Servo.class,"rflwr");
        rflwr.setDirection(Servo.Direction.REVERSE);


        voltageSensor = hardwareMap.voltageSensor.iterator().next();
        currentVoltage = voltageSensor.getVoltage();

        ll = hardwareMap.get(Limelight3A.class, "limelight");


        encoderHub = hardwareMap.get(
                LynxModule.class, "Expansion Hub 2"
        );


        if (AUTO == 1) {
            encoderHub.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
        }

        else {
            encoderHub.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);

        }

        resetPosAndIMU(hardwareMap);
    }


    public double rflwr_down = 0.2;
    public double lflwr_down = 0.2;
    public double rflwr_up = 0.7;
    public double lflwr_up = 0.7;

    public void mecDrive() {
        double y = -gamepad1.left_stick_y;
        double x = gamepad1.left_stick_x;
        double rx = gamepad1.right_stick_x;


        // what this piece of code does it counteracts the slight imperfections whenever u push right/left
        // forward/backwards whenever u drive
        double SNAP_FWD    = 0.2;
        double SNAP_STRAFE = 0.3;

        if (Math.abs(x) < SNAP_FWD * Math.abs(y)) x = 0;
        else if (Math.abs(y) < SNAP_STRAFE * Math.abs(x)) y = 0;

        // Denominator is the largest motor power (absolute value) or 1
        // This ensures all the powers maintain the same ratio,
        // but only if at least one is out of the range [-1, 1]
        double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);

        // Left side strafe sign flipped vs the example: the left front/back motors are swapped
        // on this robot, so strafing was spinning the left wheels the wrong way. reyansh btw
        double frontLeftPower = (y + x + rx) / denominator;
        double backLeftPower = (y - x + rx) / denominator;
        double frontRightPower = (y - x - rx) / denominator;
        double backRightPower = (y + x - rx) / denominator;

        fl.setPower(frontLeftPower);
        bl.setPower(backLeftPower);
        fr.setPower(frontRightPower);
        br.setPower(backRightPower);
    }


    public void bulkManual() {

        encoderHub.clearBulkCache();

    }

    // ---------------- physics shot model (with drag) ----------------
    // not final, so they can be edited in FTC Dashboard
    public static double THETA_DEG = 75;          // launch angle from horizontal
    public static double H = 48.3;                // target height minus exit height, inches
    public static double R = 1.417;               // flywheel radius, inches
    public static double TPR = 28.0 * 30 / 22;    // motor ticks per flywheel rev
    public static double EFF = 0.45;              // ball speed / wheel speed, TUNE THIS
    public static double CD = 0.5;                // drag coefficient, a guess
    public static double MASS = 0.0249;           // kg (pollen)
    public static double BALL_DIAM = 2.8;         // inches (pollen)

    // height of the ball (inches above exit) after travelling d inches, -1 if it falls short
    private static double heightAt(double speed, double d) {
        double theta = Math.toRadians(THETA_DEG);
        double radiusM = BALL_DIAM * 0.0254 / 2;
        // drag per inch travelled; 1.2 = air density in kg/m^3
        double k = 0.5 * 1.2 * CD * Math.PI * radiusM * radiusM / MASS * 0.0254;

        double x = 0, y = 0, dt = 0.005;
        double vx = speed * Math.cos(theta), vy = speed * Math.sin(theta);

        while (x < d) {
            double s = Math.hypot(vx, vy);
            double oldX = x, oldY = y;
            vx -= k * s * vx * dt;
            vy -= (386.1 + k * s * vy) * dt;
            x += vx * dt;
            y += vy * dt;
            if (y < 0 && vy < 0) return -1;
            if (x >= d) return oldY + (y - oldY) * (d - oldX) / (x - oldX);
        }
        return y;
    }

    // distance to the aim point in inches -> shooter target in ticks/s
    public static double velocityFromPhysics(double d) {
        double low = 100, high = 600; // ball speed, in/s
        for (int i = 0; i < 20; i++) {
            double mid = (low + high) / 2;
            if (heightAt(mid, d) < H) low = mid;
            else high = mid;
        }
        return high / EFF / (2 * Math.PI * R) * TPR;
    }

    // ---------------- shooter control ----------------
    public static final double kS = 2.107, kV = 0.004671, kP = 0.01, kShot = 0.0623;
    private static final double TOLERANCE = 80, READY_EXIT_MULT = 1.5;
    private static final double BRAKE_THRESHOLD = 100, MAX_BRAKE = 0.3;

    private double shooterTarget = 0, shooterVbat = 12, shooterVel = 0;
    private boolean shooterFeeding = false, shooterReady = false;
    private final ElapsedTime shooterVoltageTimer = new ElapsedTime();

    public void setVelocity(double target) { shooterTarget = target; }
    public void setFeeding(boolean feeding) { shooterFeeding = feeding; }

    // call ONCE per loop

    public void update() {
        updateShooter();
        turret.update();
    }

    private void updateShooter() {
        if (shooterVoltageTimer.milliseconds() > 500) {
            shooterVbat = Math.max(voltageSensor.getVoltage(), 6.0);
            shooterVoltageTimer.reset();
        }
        shooterVel = shooter.getVelocity();

        double absErr = Math.abs(shooterTarget - shooterVel);
        shooterReady = shooterTarget > 0
                && absErr < (shooterReady ? TOLERANCE * READY_EXIT_MULT : TOLERANCE);

        if (shooterTarget <= 0) {
            shooter.setPower(0);
            return;
        }

        // feeding (gate at the shot position): bang-bang, full power below target minus the
        // deadband, off once there
        if (Math.abs(gate.getPosition() - gateClosedPos) < 0.01) {
            shooter.setPower(shooterVel < shooterTarget - TOLERANCE ? 1.0 : 0.0);
            return;
        }

        // not feeding: PIDF (voltage-compensated feedforward + P)
        double error = shooterTarget - shooterVel;
        double power = (kS + kV * shooterTarget) / shooterVbat + kP * error;


        double minPower = (error < -BRAKE_THRESHOLD) ? -MAX_BRAKE : 0.0;
        shooter.setPower(Range.clip(power, minPower, 1.0));
    }

    public boolean isReady() { return shooterReady; }
    public double getShooterVelocity() { return shooterVel; }
}