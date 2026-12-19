package org.firstinspires.ftc.teamcode.OpMode.Services;

import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.pedro.Constants;

public class DriveService {

    private static Follower follower;

    public static void initialize(HardwareMap hardwareMap) {
        follower = Constants.create(hardwareMap);
    }

    public static void movement(Gamepad gamepad1) {
        follower.manual(
                -gamepad1.left_stick_y,
                gamepad1.left_stick_x,
                gamepad1.right_stick_x
        );

        follower.update();
    }
}