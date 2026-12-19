package org.firstinspires.ftc.teamcode.OpMode.TeleOp;

import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.OpMode.Services.AttachmentService;
import org.firstinspires.ftc.teamcode.OpMode.Services.DriveService;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@TeleOp(name = "MainTeleop", group = "TeleOp")
public class MainTeleOp extends OpMode {
    boolean manual = false;

    @Override
    public void init() {
        DriveService.initialize(hardwareMap);
        AttachmentService.initHardware(hardwareMap);
    }

    @Override
    public void loop() {
        if (gamepad2.dpadDownWasPressed()) manual = !manual;
        if (manual) AttachmentService.attachmentManual(gamepad2);
        else AttachmentService.attachmentScenarios(gamepad2);
        DriveService.movement(gamepad1);
    }
}
