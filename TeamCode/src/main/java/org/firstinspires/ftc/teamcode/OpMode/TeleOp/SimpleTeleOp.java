package org.firstinspires.ftc.teamcode.OpMode.TeleOp;

import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.pedro.Constants;

@TeleOp
public class SimpleTeleOp extends OpMode {

    private Follower follower;
    private static final double nectarPower = 2500;
    private static final double pollenPower = 2000;
    private static final double CLOSED_POLLEN_DOOR = 0.3;
    private static final double CLOSED_NECTAR_DOOR = 0.7;
    private static final double OPEN_NECTAR_DOOR   = 0.45;
    private static final double OPEN_POLLEN_DOOR   = 0.507;
    private static final double BLOCK_EVERYTHING = 0.53;
    //right trigger
    private static final double BLOCK_NECTAR     = 0.48;
    //left trigger
    private static final double BLOCK_NOTHING    = 0.7;
    //a
    double barPos = 0.5;
    double mirrorPos = 0.5;
    int barCycle = 1;
    boolean doorToggle = false;
    boolean intakeToggle = false;
    boolean nectarLaunchToggle = false;
    boolean pollenLaunchToggle = false;
    boolean manual = false;
    Servo barLeft;
    Servo barRight;
    Servo doorNectar;
    Servo doorPollen;
    DcMotorEx leftRear;
    DcMotorEx rightRear;
    DcMotorEx leftFront;
    DcMotorEx rightFront;
    DcMotorEx intake;
    DcMotorEx pollenLaunch;
    DcMotorEx nectarLaunch;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        initHardware();
    }

    @Override
    public void loop() {
        Drive();
        if (gamepad2.dpadDownWasPressed()) manual = !manual;
        if (manual)AttachmentManual();
        else scenarios();
    }
    private void Drive(){
        follower.manual(
                -gamepad1.left_stick_y,
                -gamepad1.left_stick_x,
                -gamepad1.right_stick_x
        );

        follower.update();
    }
    private void initHardware(){
        barLeft = hardwareMap.get(Servo.class, "BL");
        barRight = hardwareMap.get(Servo.class, "BR");
        doorNectar = hardwareMap.get(Servo.class, "DN");
        doorPollen = hardwareMap.get(Servo.class, "DP");
        /*leftRear = hardwareMap.get(DcMotorEx.class, "LR");
        rightRear = hardwareMap.get(DcMotorEx.class, "RR");
        leftFront = hardwareMap.get(DcMotorEx.class, "LF");
        rightFront = hardwareMap.get(DcMotorEx.class, "RF");*/
        intake = hardwareMap.get(DcMotorEx.class, "intake");
        pollenLaunch = hardwareMap.get(DcMotorEx.class, "pollenLaunch");
        nectarLaunch = hardwareMap.get(DcMotorEx.class, "nectarLaunch");

        PIDFCoefficients pidfNew = new PIDFCoefficients(2, 0.5, 0.1, 0);
        pollenLaunch.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, pidfNew);
        nectarLaunch.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, pidfNew);

        reset();
    }

    private void AttachmentManual(){
        attachmentServos();
        attachmentMotors();
    }

    private void attachmentServos(){
        bar();
        door();
    }
    private void bar(){
/*
        0.5: 3 inches above ramp
        private static final double BLOCK_EVERYTHING = 0.38;
        private static final double BLOCK_NECTAR     = 0.42;
        private static final double BLOCK_NOTHING    = 0.6;*/
        if(gamepad2.rightTriggerWasPressed()) barPos = BLOCK_EVERYTHING;

        if (gamepad2.leftTriggerWasPressed()) barPos = BLOCK_NECTAR;

        if (gamepad2.aWasPressed()) barPos = BLOCK_NOTHING;

        barLeft.setPosition(barPos);
        mirrorPos = 1-barPos;
        barRight.setPosition(mirrorPos);
    }
    private void door(){
        if(gamepad1.bWasPressed()) {
            doorToggle = !doorToggle;
            if (doorToggle) {
                doorNectar.setPosition(OPEN_NECTAR_DOOR);
                doorPollen.setPosition(CLOSED_POLLEN_DOOR);
            } else {
                doorNectar.setPosition(CLOSED_NECTAR_DOOR);
                doorPollen.setPosition(OPEN_POLLEN_DOOR);
            }
        }
    }
    private void attachmentMotors(){
        intake();
        if (gamepad2.leftBumperWasPressed()) {
            pollenLaunchToggle = !pollenLaunchToggle;
            if (pollenLaunchToggle) pollenLaunch.setVelocity(-pollenPower);
            else pollenLaunch.setVelocity(0.0);
        }
        if (gamepad2.rightBumperWasPressed()) {
            nectarLaunchToggle = !nectarLaunchToggle;
            if (nectarLaunchToggle) nectarLaunch.setVelocity(-nectarPower);
            else nectarLaunch.setVelocity(0.0);
        }
        if (gamepad2.yWasPressed()){
            if (nectarLaunchToggle || pollenLaunchToggle) {
                nectarLaunch.setVelocity(0.0);
                pollenLaunch.setVelocity(0.0);
                nectarLaunchToggle = false;
                pollenLaunchToggle = false;
            } else {
                nectarLaunch.setVelocity(-nectarPower);
                pollenLaunch.setVelocity(-pollenPower);
                nectarLaunchToggle = true;
                pollenLaunchToggle = true;
            }
        }
    }
    private void intake() {
        if (gamepad2.xWasPressed()){
            intakeToggle = !intakeToggle;
            if (intakeToggle) intake.setPower(-1);
            else intake.setPower(0.0);
        }
    }
    private void reset(){
        barLeft.setPosition(0.5);
        barRight.setPosition(0.5);
        doorNectar.setPosition(CLOSED_NECTAR_DOOR);
        doorPollen.setPosition(OPEN_POLLEN_DOOR);
        intake.setPower(0.0);
        pollenLaunch.setVelocity(0.0);
        nectarLaunch.setVelocity(0.0);
    }
    private void Telemetry(){
        boolean alignment;
        if (barPos == barLeft.getPosition()) alignment = true;
        else alignment = false;
        telemetry.addData("Manual", Boolean.toString(manual));
        telemetry.addData("intakeToggle", Boolean.toString(intakeToggle));
        telemetry.addData("intake power", intake.getPower());
        telemetry.addData("barPos and bar position alignment", Boolean.toString(alignment));
    }
    private void manual() {
        attachmentServos();
        attachmentMotors();
    }
    private void scenarios() {
        if (gamepad2.aWasPressed()) scenario1();
        if (gamepad2.bWasPressed()) scenario2();
        if (gamepad2.yWasPressed()) scenario3();
        barLeft.setPosition(barPos);
        mirrorPos = 1-barPos;
        barRight.setPosition(mirrorPos);
    }
    private void scenario1() {
        barPos = BLOCK_EVERYTHING;
        doorPollen.setPosition(OPEN_POLLEN_DOOR);
        doorNectar.setPosition(CLOSED_NECTAR_DOOR);
        nectarLaunch.setVelocity(0.0);
        pollenLaunch.setVelocity(0.0);
    }
    private void scenario2() {
        barPos = BLOCK_NECTAR;
        doorPollen.setPosition(OPEN_POLLEN_DOOR);
        doorNectar.setPosition(CLOSED_NECTAR_DOOR);
        nectarLaunch.setVelocity(0.0);
        pollenLaunch.setVelocity(pollenPower);
    }
    private void scenario3() {
        barPos = BLOCK_NOTHING;
        doorPollen.setPosition(CLOSED_POLLEN_DOOR);
        doorNectar.setPosition(OPEN_NECTAR_DOOR);
        nectarLaunch.setVelocity(nectarPower);
        pollenLaunch.setVelocity(0.0);
    }
}
