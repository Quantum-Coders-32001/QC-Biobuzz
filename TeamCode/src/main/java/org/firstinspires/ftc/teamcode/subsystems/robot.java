package org.firstinspires.ftc.teamcode.subsystems;

import static org.firstinspires.ftc.teamcode.subsystems.PinpointUtil.resetPosAndIMU;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.Range;


import java.util.List;

public abstract class robot extends OpMode {
    private static final double kS = 0, kV = 0, kP = 0, kShot = 0; // your values
    private static final double BRAKE_THRESHOLD = 100, TOLERANCE = 40;
    private double target = 0;
    public  DcMotor fl, fr, bl, br, transferL, transferR;
    public  DcMotorEx shooter;
    public  Servo rflwr, lflwr, gate;
    public  VoltageSensor voltageSensor;

    private List<LynxModule> allHubs;

    public  Turret turret;

    public  double gateClosedPos = 0.55;
    public  double gateOpenPos = 0.8;

    public double currentVoltage = 13.35;

    public static int AUTO = 1;

    public static int MANUAL = 67;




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

        /*

        rflwr = hardwareMap.get(Servo.class,"rflwr");
        lflwr = hardwareMap.get(Servo.class, "lflwr");
        rflwr.setDirection(Servo.Direction.REVERSE);

         */



        voltageSensor = hardwareMap.voltageSensor.iterator().next();
        currentVoltage = voltageSensor.getVoltage();


        allHubs = hardwareMap.getAll(LynxModule.class);

        if (AUTO == 1) {
            for (LynxModule hub : allHubs) {
                hub.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
            }
        }
        else {
            for (LynxModule module : allHubs) {
                module.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);
            }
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
        double frontLeftPower = (y - x + rx) / denominator;
        double backLeftPower = (y + x + rx) / denominator;
        double frontRightPower = (y - x - rx) / denominator;
        double backRightPower = (y + x - rx) / denominator;

        fl.setPower(frontLeftPower);
        bl.setPower(backLeftPower);
        fr.setPower(frontRightPower);
        br.setPower(backRightPower);
    }


    public void setVelocity(double velocity) {
        setVelocity(velocity, false);
    }

    public void setVelocity(double velocity, boolean feeding) {
        target = velocity;
        if (target <= 0) {
            shooter.setPower(0);
            return;
        }

        double error = target - shooter.getVelocity();
        double ff = (kS + kV * target) / voltageSensor.getVoltage();
        double power = ff + kP * error;
        if (feeding) power += kShot;

        double minPower = (error < -BRAKE_THRESHOLD) ? -0.3 : 0.0;
        shooter.setPower(Range.clip(power, minPower, 1.0));
    }

    public boolean isReady() {
        return target > 0 && Math.abs(target - shooter.getVelocity()) < TOLERANCE;
    }

    public void bulkManual() {
        for (LynxModule module : allHubs) {
            module.clearBulkCache();
        }
    }


}
