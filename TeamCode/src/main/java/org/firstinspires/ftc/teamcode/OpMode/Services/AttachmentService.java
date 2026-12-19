package org.firstinspires.ftc.teamcode.OpMode.Services;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import org.firstinspires.ftc.teamcode.OpMode.Services.Timer;
public class AttachmentService {
    private static final double nectarPower = 1800;
    private static final double pollenPower = 1800;
    private static final double CLOSED_POLLEN_DOOR = 0.3;
    private static final double CLOSED_NECTAR_DOOR = 0.7;
    private static final double OPEN_NECTAR_DOOR   = 0.3;
    private static final double OPEN_POLLEN_DOOR   = 0.9;
    private static final double BLOCK_EVERYTHING = 0.53;
    //right trigger
    private static final double BLOCK_NECTAR     = 0.48;
    //left trigger
    private static final double BLOCK_NOTHING    = 0.3;
    //a
    static double barPos = 0.5;
    static double mirrorPos = 0.5;
    static int barCycle = 1;
    static int debug = 0;
    static boolean doorToggle = false;
    static boolean intakeToggle = false;
    static boolean nectarLaunchToggle = false;
    static boolean pollenLaunchToggle = false;
    static boolean oscillate = false;
    static boolean oscillation = false;
    static Timer closedTimer = new Timer(0.4);
    static Timer openTimer = new Timer(0.1);
    static Servo barLeft;
    static Servo barRight;
    static Servo doorNectar;
    static Servo doorPollen;
    static DcMotorEx leftRear;
    static DcMotorEx rightRear;
    static DcMotorEx leftFront;
    static DcMotorEx rightFront;
    static DcMotorEx intake;
    static DcMotorEx pollenLaunch;
    static DcMotorEx nectarLaunch;
    public static void initHardware(HardwareMap hardwareMap){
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

        PIDFCoefficients pidfNew = new PIDFCoefficients(3000, 0, 1, 100);
        pollenLaunch.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, pidfNew);
        nectarLaunch.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, pidfNew);

        reset();
    }
    public static void reset(){
        barLeft.setPosition(0.5);
        barRight.setPosition(0.5);
        doorNectar.setPosition(CLOSED_NECTAR_DOOR);
        doorPollen.setPosition(OPEN_POLLEN_DOOR);
        intake.setPower(0.0);
        pollenLaunch.setVelocity(0.0);
        nectarLaunch.setVelocity(0.0);
    }

    public static void attachmentScenarios(Gamepad gamepad2){
        if (gamepad2.aWasPressed()) scenario1();
        if (gamepad2.bWasPressed()) scenario2();
        if (gamepad2.yWasPressed()) scenario3();
        barLeft.setPosition(barPos);
        mirrorPos = 1-barPos;
        barRight.setPosition(mirrorPos);
    }
    public static void scenario1() {
        barPos = BLOCK_EVERYTHING;
        doorPollen.setPosition(OPEN_POLLEN_DOOR);
        doorNectar.setPosition(CLOSED_NECTAR_DOOR);
        nectarLaunch.setVelocity(0.0);
        pollenLaunch.setVelocity(0.0);
    }
    public static void scenario2() {
        barPos = BLOCK_NECTAR;
        doorPollen.setPosition(OPEN_POLLEN_DOOR);
        doorNectar.setPosition(CLOSED_NECTAR_DOOR);
        nectarLaunch.setVelocity(0.0);
        pollenLaunch.setVelocity(pollenPower);
    }
    public static void scenario3() {
        barPos = BLOCK_NOTHING;
        doorPollen.setPosition(CLOSED_POLLEN_DOOR);
        doorNectar.setPosition(OPEN_NECTAR_DOOR);
        nectarLaunch.setVelocity(nectarPower);
        pollenLaunch.setVelocity(0.0);
    }
    public static void attachmentManual(Gamepad gamepad2){
        if(gamepad2.rightTriggerWasPressed()) barPos = BLOCK_EVERYTHING;

        if (gamepad2.leftTriggerWasPressed()) barPos = BLOCK_NECTAR;

        if (gamepad2.aWasPressed()) barPos = BLOCK_NOTHING;

        barLeft.setPosition(barPos);
        mirrorPos = 1-barPos;
        barRight.setPosition(mirrorPos);

        //door

        if(gamepad2.bWasPressed()) {
            doorToggle = !doorToggle;
            if (doorToggle) {
                oscillate = false;
                doorNectar.setPosition(OPEN_NECTAR_DOOR);
                doorPollen.setPosition(CLOSED_POLLEN_DOOR);
            } else {
                oscillate = true;
                doorNectar.setPosition(CLOSED_NECTAR_DOOR);
                doorPollen.setPosition(OPEN_POLLEN_DOOR);
            }
        }
        if (oscillate) {
            if (openTimer.isDone() && closedTimer.isDone()) {
                oscillation = !oscillation;
                if (oscillation) openTimer.reset();
                else closedTimer.reset();
                debug ++;
            }
            doorNectar.setPosition(oscillation ? 0.7 : 1);

            //Motors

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
    }
    private void intake (Gamepad gamepad2){
        if (gamepad2.xWasPressed()){
            intakeToggle = !intakeToggle;
            if (intakeToggle) intake.setPower(-1);
            else intake.setPower(0.0);
        }
    }
}
