package org.firstinspires.ftc.teamcode.OpMode.autos;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import static com.pedropathing.ivy.Scheduler.isScheduled;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;

import org.firstinspires.ftc.teamcode.OpMode.Services.Timer;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@Autonomous
public class WorkingRedTwoTipAutoFromPPVisHopefully extends OpMode {

    private final PoseFactory poseFactory = PoseFactory.degrees();
    private Follower follower;
    private Timer timer = new Timer(4);
    private int counter = 0;

    private final Pose start = poseFactory.of(56, 8, 90);
    private final Pose path1 = poseFactory.of(12.4191, 37.9308, 160);
    private final Pose point2Start = poseFactory.of(12.4191, 37.9308, 160);
    private final Pose point2 = poseFactory.of(58.3973, 116.4101, -90);
    private final Pose point2Control1 = poseFactory.of(40.5325, 39.994, 0);
    private final Pose point2Control2 = poseFactory.of(5.3421, 102.1484, 0);
    private final Pose point3Start = poseFactory.of(58.3973, 116.4101, -90);
    private final Pose point3 = poseFactory.of(39.3372, 128.6401, 70);
    private final Pose point3Control1 = poseFactory.of(43.3155, 117.026, 0);
    private final Pose point4Start = poseFactory.of(39.3372, 128.6401, 70);
    private final Pose point4 = poseFactory.of(58.8245, 116.2289, -90);
    private final Pose point4Control1 = poseFactory.of(42.8033, 116.9384, 0);
    private final Pose point5Start = poseFactory.of(58.8245, 116.2289, -90);
    private final Pose point5 = poseFactory.of(14.6872, 90.1204, -90);

    @Override
    public void init() {
        Scheduler.reset();

        follower = Constants.create(hardwareMap);
        follower.setPose(start);
    }
    @Override
    public void start() {
        schedule(follow(follower, flower1()));
        timer.reset();
    }

    @Override
    public void loop() {
        if(timer.isDone() && counter == 0) {
            schedule(follow(follower, shoot2()));
            counter++;
            timer.reset();
        }
        if(timer.isDone() && counter == 1) {
            schedule(follow(follower, flower2()));
            counter++;
            timer.reset();
        }
        if(timer.isDone() && counter == 2) {
            schedule(follow(follower, shoot3()));
            counter++;
            timer.reset();
        }
        if(timer.isDone() && counter == 3) {
            schedule(follow(follower, park()));
            counter++;
        }

        follower.update();
        Scheduler.execute();
    }

    public Path flower1() {
        return Paths.line(start, path1).linear(start, path1);
    }

    public Path shoot2() {
        return Paths.curve(point2Start, point2Control1, point2Control2, point2).linear(point2Start, point2);
    }

    public Path flower2() {
        return Paths.curve(point3Start, point3Control1, point3).linear(point3Start, point3);
    }

    public Path shoot3() {
        return Paths.curve(point4Start, point4Control1, point4).linear(point4Start, point4);
    }

    public Path park() {
        return Paths.line(point5Start, point5).linear(point5Start, point5);
    }
}

