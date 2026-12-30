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

    public shooter shooterSubsystem;

    public  DcMotor fl, fr, bl, br, transferL, transferR;
    public  DcMotorEx shooter;
    public  Servo rflwr, gate;
    public  VoltageSensor voltageSensor;

    private LynxModule encoderHub;

    public  Turret turret;

    public static double gateClosedPos = 0.3;
    public static double gateOpenPos = 0.47;

    public double currentVoltage = 13.35;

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

        shooterSubsystem = new shooter(shooter, gate);

        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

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

    public void initBotinAuto() {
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

        shooterSubsystem = new shooter(shooter, gate);

        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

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


        resetPosAndIMU(hardwareMap);
    }


    public double rflwr_down = 0.2;
    public double rflwr_up = 0.7;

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
}