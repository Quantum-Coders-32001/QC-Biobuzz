package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.TurretConfig;

@TeleOp
public class TurretFFTuner extends LinearOpMode {

    private static final int MOVE_TICKS = 20;   // about 0.5 deg
    private DcMotorEx motor;
    private Turret turret;

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        motor = hardwareMap.get(DcMotorEx.class, "turret");
        turret = new Turret(motor, true);   // turret must be facing forward
        TurretConfig.USE_ANGLE_FF = false;
        double[] table = TurretConfig.FF_TABLE;

        waitForStart();

        for (int i = 0; i < table.length && opModeIsActive(); i++) {
            double angle = -180 + i * TurretConfig.FF_TABLE_STEP_DEG;

            goTo(angle);
            double plus = breakaway(1);
            goTo(angle);
            double minus = breakaway(-1);

            table[i] = (plus - minus) / 2;
            telemetry.addData("angle", angle);
            telemetry.addData("friction", "%.3f", table[i]);
            telemetry.update();
        }

        while (opModeIsActive()) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < table.length; i++) {
                s.append(String.format("%.3f, ", table[i]));
                if (i % 6 == 5) s.append("\n");
            }
            telemetry.addLine(s.toString());
            telemetry.update();
            sleep(500);
        }
    }

    private void goTo(double angle) {
        turret.setManualTarget(angle);
        long end = System.currentTimeMillis() + 1200;
        while (opModeIsActive() && System.currentTimeMillis() < end) {
            turret.update(0, 0, 0, 0, 0);
        }
        motor.setPower(0);
        sleep(300);
    }

    private double breakaway(int dir) {
        int start = motor.getCurrentPosition();
        double p = 0;
        while (opModeIsActive() && p < 0.4) {
            p += 0.002;
            motor.setPower(dir * p);
            sleep(20);
            if (Math.abs(motor.getCurrentPosition() - start) > MOVE_TICKS) break;
        }
        motor.setPower(0);
        return dir * p;
    }
}