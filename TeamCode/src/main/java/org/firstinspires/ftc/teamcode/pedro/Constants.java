package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.follower.Follower;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.Encoder;
import com.pedropathing.revhub.localizers.ThreeWheelConfig;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

public class Constants {
    public static Follower create(HardwareMap h) {
        // return new Follower(Drivetrain, Localizer, Foresight);
        return null;
    }
    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("leftFront");
        c.frontRightName.set("rightFront");
        c.backLeftName.set("leftRear");
        c.backRightName.set("rightRear");
        c.frontLeftDirection.set(DcMotorSimple.Direction.FORWARD);
        c.frontRightDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backLeftDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backRightDirection.set(DcMotorSimple.Direction.REVERSE);
    });
/* 1st try
    public static ThreeWheelConfig localizerConfig = new ThreeWheelConfig(c -> {
        c.leftEncoderName.set("leftRear");
        c.rightEncoderName.set("rightRear");
        c.strafeEncoderName.set("rightFront");
        c.leftPodY.set(4.137273283647746);
        c.rightPodY.set(-2.070090356962129);
        c.strafePodX.set(1.2884385159891059);
        c.forwardTicksToInches.set(0.0030446538659641056);
        c.strafeTicksToInches.set(0.002948765204570586);
        c.turnTicksToRadians.set(0.002450953058694188);
        c.leftEncoderDirection.set(Encoder.FORWARD);
        c.rightEncoderDirection.set(Encoder.FORWARD);
        c.strafeEncoderDirection.set(Encoder.FORWARD);
    });*/
    // 2nd try
    public static ThreeWheelConfig localizerConfig = new ThreeWheelConfig(c -> {
        c.leftEncoderName.set("leftRear");
        c.rightEncoderName.set("rightRear");
        c.strafeEncoderName.set("rightFront");
        c.leftPodY.set(4.4603823142968375);
        c.rightPodY.set(-3.337720353510074);
        c.strafePodX.set(0.9639984303801157);
        c.forwardTicksToInches.set(0.0029713113466490366);
        c.strafeTicksToInches.set(0.0029782217534280574);
        c.turnTicksToRadians.set(0.00309187379985125);
        c.leftEncoderDirection.set(Encoder.FORWARD);
        c.rightEncoderDirection.set(Encoder.FORWARD);
        c.strafeEncoderDirection.set(Encoder.FORWARD);
        //c.manualBrakeMode.set(true);
    });
}