package org.firstinspires.ftc.teamcode.subsystems;

import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.sequential;

import static org.firstinspires.ftc.teamcode.subsystems.robot.gateClosedPos;
import static org.firstinspires.ftc.teamcode.subsystems.robot.gateOpenPos;

import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;

public class ivyCommands {

    private final shooter shooterSubsystem;
    private final Servo gate;

    private final DcMotor transferL, transferR;

    public ivyCommands(shooter shooterSubsystem, Servo gate, DcMotor transferL, DcMotor transferR) {
        this.shooterSubsystem = shooterSubsystem;
        this.gate = gate;
        this.transferL = transferL;
        this.transferR = transferR;
    }

    public Command shoot() {
        return sequential(
                waitUntil(shooterSubsystem::isReady),
                instant(() -> {
                    gate.setPosition(gateOpenPos);
                    transferL.setPower(1);
                    transferR.setPower(1);
                }),
                waitMs(550),
                instant(() -> {
                    gate.setPosition(gateOpenPos);
                    transferL.setPower(0);
                    transferR.setPower(0);
                })
        );
    }

    public Command intake(double time) {
        return sequential(
                instant(() -> {
                    transferL.setPower(1);
                    transferR.setPower(1);
                }),
                waitMs(time),
                instant(() -> {
                    transferL.setPower(0);
                    transferR.setPower(0);
                })
        );
    }
}
