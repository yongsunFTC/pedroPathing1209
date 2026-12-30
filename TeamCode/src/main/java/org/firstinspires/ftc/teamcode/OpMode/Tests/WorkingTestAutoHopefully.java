package org.firstinspires.ftc.teamcode.OpMode.Tests;

import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;

import com.pedropathing.api.Paths;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import org.firstinspires.ftc.teamcode.OpMode.Services.Timer;

import org.firstinspires.ftc.teamcode.pedro.Constants;

@Autonomous (name = "TestingAuto", group = "Autonomous")
public class WorkingTestAutoHopefully extends OpMode {

        private Follower follower;

        DcMotorEx PollenLaunch;

        int counter = 0;

        int TheCoolerCounter = 0;

        private final Timer timer = new Timer(3);
        private final Timer TheCoolerTimer = new Timer(5);

    private final PoseFactory poseFactory = PoseFactory.degrees();

    //ShooterAngleTest Variables

    //private final Pose start = poseFactory.of(15, 132.501, 90);
    private final Pose Spath1 = poseFactory.of(18, 132.501, 100);
    private final Pose Spath2 = poseFactory.of(20, 132.501, 110);
    private final Pose Spath3 = poseFactory.of(18, 132.501, 120);
    private final Pose Spath4 = poseFactory.of(15, 132.501, 130);

    public Path Spath1() { return Paths.line(start, Spath1).linear(start, Spath1); }
    public Path Spath2() { return Paths.line(start, Spath1).linear(start, Spath2); }
    public Path Spath3() { return Paths.line(start, Spath1).linear(start, Spath3); }
    public Path Spath4() { return Paths.line(start, Spath1).linear(start, Spath4); }

    //Precision test Variables

        //private final Pose start = poseFactory.of(61.5, 9, -90);
        private final Pose path1 = poseFactory.of(61.5, 32, -90);
        private final Pose point2start = poseFactory.of(61.5, 32, -90);
        private final Pose point2 = poseFactory.of(37.5, 32, -90);
        private final Pose point3start = poseFactory.of(37.5, 32, -90);
        private final Pose point3 = poseFactory.of(35.4201, 22.8618, -45);

        public Path path1() {
            return Paths.line(start, path1).linear(start, path1);
        }

        public Path path2() {
            return Paths.line(point2start, point2).linear(point2start, point2);
        }

        public Path path3() {
            return Paths.line(point3start, point3).linear(point3start, point3);
        }

        //Turn test variables

    private final Pose start = poseFactory.of(0, 0, -90);
    private final Pose Tpath1 = poseFactory.of(10, 10, 90);
    private final Pose Tpath2 = poseFactory.of(0, 0, 90);

    public Path Tpath1() {return Paths.line(start, Tpath1).linear(start, Tpath1);}

    public Path Tpath2() {return Paths.line(Tpath1, Tpath2).linear(Tpath1, Tpath2);}


    @Override
        public void init() {
            Scheduler.reset();

            follower = Constants.create(hardwareMap);
            follower.setPose(start);
        }
        @Override
        public void start() {
        schedule(follow(follower, Tpath1()));
        //schedule(follow(follower, Tpath2()));
        /*if (timer.isDone() ){ schedule(follow(follower, path1())); counter++; }
        schedule(follow(follower, path2()));
        schedule(follow(follower, path3()));
        schedule(follow(follower, path4()));
            //schedule(follow(follower, path5()));*/

            TheCoolerTimer.reset();
        }

        @Override
        public void loop() {
            //shooterAngleTest();
            //precisionTest();
            follower.update();
            Scheduler.execute();
            telemetry.addData("position", follower.pose());

        }
    private void shooterAngleTest() {
        if (timer.isDone() && counter == 0) {
            schedule(follow(follower, Spath1()));
            counter++;
            timer.reset();
        }
        if (timer.isDone() && counter == 1) {
            schedule(follow(follower, Spath2()));
            counter++;
            timer.reset();
        }
        if (timer.isDone() && counter == 2) {
            schedule(follow(follower, Spath3()));
            counter++;
            timer.reset();
        }
        if (timer.isDone() && counter == 3) {
            schedule(follow(follower, Spath4()));
            counter++;
            timer.reset();
        }
    }
    
    private void precisionTest() {
            //if the timer is done and the counter is at the right value (increment by 1), then
        // it follows the path
        //timer starts on ??
            if (TheCoolerTimer.isDone() && TheCoolerCounter == 0) {
                schedule(follow(follower, path1()));
                TheCoolerCounter++;
                //reset the timer
                TheCoolerTimer.reset();
            }
        if (TheCoolerTimer.isDone() && TheCoolerCounter == 1) {
            schedule(follow(follower, path2()));
            TheCoolerCounter++;
            TheCoolerTimer.reset();
        }
        if (TheCoolerTimer.isDone() && TheCoolerCounter == 2) {
            schedule(follow(follower, path3()));
        }
    }
}
