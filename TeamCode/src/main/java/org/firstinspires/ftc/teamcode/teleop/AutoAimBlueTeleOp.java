package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "AutoAim Blue", group = "teleop")
public class AutoAimBlueTeleOp extends AutoAimTeleOpBase {
    @Override
    protected boolean isRed() {
        return false;
    }
}