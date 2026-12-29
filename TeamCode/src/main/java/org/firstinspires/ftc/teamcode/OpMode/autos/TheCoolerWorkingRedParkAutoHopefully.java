package org.firstinspires.ftc.teamcode.OpMode.autos;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;


@Disabled
public class TheCoolerWorkingRedParkAutoHopefully extends OpMode {

        private Follower follower;

        @Override
        public void init() {
            Scheduler.reset();
        }
        @Override
        public void start() {
            //schedule(follow(follower, path1()));
            //schedule(follow(follower, path2()));
            //schedule(follow(follower, path3()));
            //schedule(follow(follower, path4()));
            //schedule(follow(follower, path5()));
        }
        @Override
        public void loop() {
            follower.update();
            Scheduler.execute();
        }
    }
