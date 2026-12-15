package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.Encoder;
import com.pedropathing.revhub.localizers.ThreeWheelConfig;
import com.pedropathing.revhub.localizers.ThreeWheelLocalizer;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

public class Constants {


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
    public static ThreeWheelConfig localizerConfig = new ThreeWheelConfig(c -> {
        c.leftEncoderName.set("leftRear");
        c.rightEncoderName.set("rightRear");
        c.strafeEncoderName.set("rightFront");
        c.leftPodY.set(4.428675254583294);
        c.rightPodY.set(-2.699410294244694);
        c.strafePodX.set(0.5940071290689957);
        c.forwardTicksToInches.set(0.0029998045806239274);
        c.strafeTicksToInches.set(0.002967359050445104);
        c.turnTicksToRadians.set(0.0028382181488412505);
        c.leftEncoderDirection.set(Encoder.FORWARD);
        c.rightEncoderDirection.set(Encoder.FORWARD);
        c.strafeEncoderDirection.set(Encoder.FORWARD);
    });
    /*third try
    public static ThreeWheelConfig localizerConfig = new ThreeWheelConfig(c -> {
        c.leftEncoderName.set("leftRear");
        c.rightEncoderName.set("rightRear");
        c.strafeEncoderName.set("rightFront");
        c.leftPodY.set(4.872671174923248);
        c.rightPodY.set(-2.8404806672640732);
        c.strafePodX.set(0.9449727307285903);
        c.forwardTicksToInches.set(0.0030015584248034377);
        c.strafeTicksToInches.set(0.002981736861721953);
        c.turnTicksToRadians.set(0.0030495319863375545);
        c.leftEncoderDirection.set(Encoder.FORWARD);
        c.rightEncoderDirection.set(Encoder.FORWARD);
        c.strafeEncoderDirection.set(Encoder.FORWARD);
    });*/
public static ForesightConfig foresightConfig = new ForesightConfig(
            c -> {
                Controller primaryTranslationalForward = Controller.proportional(1.0760026530095206);
                Controller secondaryTranslationalForward = Controller.proportional(0.39755422896660875);
                Controller primaryTranslationalLateral = Controller.proportional(1.3695919098649019);
                Controller secondaryTranslationalLateral = Controller.proportional(0.5060276145252484);

                c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                c.coast.set(Controller.proportionalFeedforward(0.018177258513328746));
                c.brake.set(Controller.proportionalFeedforward(0.015450669736329433));

                c.headingFeedback.set(Controller.proportional(3.4338622973504505));
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.06494999728698841, 0.0036262561348212917));

                c.linearBrakeCoefficients.set(Matrix.diag(0.07309070151898342, 0.0437244432241585));
                c.quadraticBrakeCoefficients.set(Matrix.diag(0.0012186873644256654, 0.002432487628070546));

                c.maxAchievableForwardVelocity.set(60.92903637547363);
                c.maxAchievableStrafeVelocity.set(46.40168721465269);
                c.naturalForwardDeceleration.set(53.95180054200659);
                c.naturalStrafeDeceleration.set(76.60951428877357);
            }
    );
public static Follower create(HardwareMap h) {
    return new Follower(
            new ThreeWheelLocalizer(h,localizerConfig),
            new Mecanum(h,drivetrainConfig),
            new Foresight(foresightConfig)
    );
}
}