package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "AutoAim Red", group = "teleop")
public class AutoAimRedTeleOp extends AutoAimTeleOpBase {
    @Override
    protected boolean isRed() {
        return true;
    }
}