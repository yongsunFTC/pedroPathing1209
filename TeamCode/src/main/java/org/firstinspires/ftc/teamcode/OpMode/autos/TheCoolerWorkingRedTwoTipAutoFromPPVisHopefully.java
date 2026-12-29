package org.firstinspires.ftc.teamcode.OpMode.autos;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;

@Autonomous (name = "TwoTRed", group = "Autonomous")
public class TheCoolerWorkingRedTwoTipAutoFromPPVisHopefully extends OpMode {

    private Follower follower;


        private final PoseFactory poseFactory = PoseFactory.degrees();

        private final Pose start = poseFactory.of(AutoGeneralValues.RedCenter, AutoGeneralValues.Bottom, 90);

    private final Pose shoot1 = poseFactory.of(AutoGeneralValues.RedCenter, AutoGeneralValues.Bottom, AutoGeneralValues.PollenLaunchAngleForward);
        private final Pose path1 = poseFactory.of(11.8674, 38.0687, 160);
        private final Pose point2Start = poseFactory.of(11.8674, 38.0687, 160);
        private final Pose point2 = poseFactory.of(62.7823, 131.965, -AutoGeneralValues.PollenLaunchAngleForward);
        private final Pose point2Control1 = poseFactory.of(31.2493, 71.4095, 0);
        private final Pose point2Control2 = poseFactory.of(12.9545, 87.8879, 0);
        private final Pose point2Control3 = poseFactory.of(45.1289, 102.1537, 0);
        private final Pose point3Start = poseFactory.of(62.7823, 131.965, -AutoGeneralValues.PollenLaunchAngleForward);
        private final Pose point3 = poseFactory.of(35.2242, 129.4453, 70);
        private final Pose point3Control1 = poseFactory.of(49.1053, 113.5417, 0);
        private final Pose point4Start = poseFactory.of(35.2242, 129.4453, 70);
        private final Pose point4 = poseFactory.of(62.2384, 131.016, -AutoGeneralValues.PollenLaunchAngleForward);
        private final Pose point4Control1 = poseFactory.of(47.7326, 113.6735, 0);
        private final Pose point5Start = poseFactory.of(62.2384, 131.016, -AutoGeneralValues.PollenLaunchAngleForward);
        private final Pose point5 = poseFactory.of(15.1408, 89.3074, -AutoGeneralValues.PollenLaunchAngleForward);
        private final Pose point5Control1 = poseFactory.of(28.883, 109.281, 0);
        private final Pose point5Control2 = poseFactory.of(35.6249, 77.0968, 0);

    @Override
    public void init() {
        Scheduler.reset();
    }
    @Override
    public void start() {
        schedule(follow(follower, flower1()));
        schedule(follow(follower, shoot2()));
        schedule(follow(follower, flower2()));
        schedule(follow(follower, shoot3()));
        schedule(follow(follower, park()));
    }

    @Override
    public void loop() {
        follower.update();
        Scheduler.execute();
    }
        public Path shoot1() {
        return Paths.line(start, shoot1 ).linear(start, shoot1);
    }
        public Path flower1() {
            return Paths.line(shoot1, path1).linear(shoot1, path1);
        }

        public Path shoot2() {
            return Paths.curve(point2Start, point2Control1, point2Control2, point2Control3, point2).linear(point2Start, point2);
        }

        public Path flower2() {
            return Paths.curve(point3Start, point3Control1, point3).linear(point3Start, point3);
        }

        public Path shoot3() {
            return Paths.curve(point4Start, point4Control1, point4).linear(point4Start, point4);
        }

        public Path park() {
            return Paths.curve(point5Start, point5Control1, point5Control2, point5).linear(point5Start, point5);
        }


    }

