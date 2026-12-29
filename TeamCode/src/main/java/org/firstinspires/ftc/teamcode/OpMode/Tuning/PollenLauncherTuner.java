package org.firstinspires.ftc.teamcode.OpMode.Tuning;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pollen launcher tuner for Panels: http://192.168.43.1:8001
 *
 * Runs its own fast velocity loop in RUN_WITHOUT_ENCODER, so it isn't limited by the hub's
 * 20 Hz built-in PIDF or the ~85% speed cap of RUN_USING_ENCODER.
 *   power = (kF * target + kP * error) * 12V / battery voltage
 *   plus optional bang-bang (full power when far below target)
 *   plus an optional kick of extra power right after a shot is detected.
 *
 * Gamepad 1:
 *   A            launcher on/off
 *   X            intake (feeding) on/off. With GATE_FEED, the intake only runs while
 *                the launcher is at speed, so each pollen waits for recovery.
 *   Y            clear the shot log
 *   B            start/stop recording a CSV log (one row per loop)
 *   Dpad up/down target +/- TARGET_STEP ticks/s
 *
 * Logs go to LOG_FOLDER on the Control Hub (default /sdcard/FIRST/data), one file per
 * recording, named launcher_yyyyMMdd_HHmmss.csv. The current settings are written into the
 * file header. Pull them with:  adb pull /sdcard/FIRST/data
 * and convert with tools/launcher_csv_to_hdf5.py.
 *
 * Shots are detected automatically from the speed dip. For each shot the log shows how far
 * the speed dropped and how long it took to recover. Graph target / velocity / power in
 * Panels and tune kF, kP and KICK_POWER until 4 shots in a row look the same.
 */
@Configurable
@TeleOp(name = "Pollen Launcher Tuner", group = "Tuning")
public class PollenLauncherTuner extends LinearOpMode {

    // ---------- Hardware (names match SimpleTeleOp) ----------
    public static String LAUNCH_MOTOR_NAME = "pollenLaunch";
    public static boolean LAUNCH_MOTOR_REVERSED = true;  // SimpleTeleOp spins it with negative velocity
    public static String INTAKE_NAME = "intake";
    public static double INTAKE_POWER = -1.0;
    public static boolean GATE_FEED = false;              // only feed while the launcher is at speed

    // Servo positions for the pollen path (same as SimpleTeleOp scenario2)
    public static boolean SET_SERVOS = true;
    public static double BAR_POS = 0.48;                 // BLOCK_NECTAR; right bar mirrors (1 - pos)
    public static double POLLEN_DOOR_POS = 0.507;        // OPEN_POLLEN_DOOR
    public static double NECTAR_DOOR_POS = 0.7;          // CLOSED_NECTAR_DOOR

    // ---------- Target ----------
    public static double TARGET_TPS = 1700;              // ticks/s, SimpleTeleOp pollenPower
    public static double TARGET_STEP = 25;

    // ---------- Controller ----------
    public static double kF = 0.0004;   // tune first: launcher should hold close to target with kP = 0
    public static double kP = 0.002;
    public static boolean BANG_BANG = true;
    public static double BANG_THRESHOLD_TPS = 150;       // full power when this far below target
    public static double NOMINAL_VOLTAGE = 12.0;

    // ---------- Shot kick ----------
    public static double KICK_POWER = 0.0;               // extra power after a shot is detected, e.g. 0.2
    public static long KICK_MS = 80;

    // ---------- Measurement ----------
    public static double READY_TOLERANCE_TPS = 30;       // "at speed" when |error| is below this
    public static double SHOT_DETECT_DROP_TPS = 60;      // a dip this big counts as a shot
    public static double VELOCITY_FILTER = 0.3;          // 0..1, higher = less smoothing

    // ---------- CSV logging ----------
    public static String LOG_FOLDER = "/sdcard/FIRST/data";

    private BufferedWriter log = null;
    private String logName = "";
    private long logStartNs = 0;
    private int logRows = 0;

    @Override
    public void runOpMode() {
        TelemetryManager panels = PanelsTelemetry.INSTANCE.getTelemetry();

        List<LynxModule> hubs = hardwareMap.getAll(LynxModule.class);
        for (LynxModule hub : hubs) hub.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);

        DcMotorEx launcher = hardwareMap.get(DcMotorEx.class, LAUNCH_MOTOR_NAME);
        launcher.setDirection(LAUNCH_MOTOR_REVERSED
                ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        launcher.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        launcher.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        launcher.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        DcMotorEx intake = hardwareMap.tryGet(DcMotorEx.class, INTAKE_NAME);
        VoltageSensor battery = hardwareMap.voltageSensor.iterator().next();

        if (SET_SERVOS) {
            Servo barLeft = hardwareMap.tryGet(Servo.class, "BL");
            Servo barRight = hardwareMap.tryGet(Servo.class, "BR");
            Servo doorPollen = hardwareMap.tryGet(Servo.class, "DP");
            Servo doorNectar = hardwareMap.tryGet(Servo.class, "DN");
            if (barLeft != null) barLeft.setPosition(BAR_POS);
            if (barRight != null) barRight.setPosition(1 - BAR_POS);
            if (doorPollen != null) doorPollen.setPosition(POLLEN_DOOR_POS);
            if (doorNectar != null) doorNectar.setPosition(NECTAR_DOOR_POS);
        }

        panels.debug("A = launcher, X = intake, Y = clear log, B = record CSV, dpad = target");
        if (intake == null) panels.debug("No motor named '" + INTAKE_NAME + "': feed by hand");
        panels.update(telemetry);

        waitForStart();

        boolean launcherOn = false, feeding = false;
        boolean lastA = false, lastX = false, lastY = false, lastB = false, lastUp = false, lastDown = false;

        long lastPos = launcher.getCurrentPosition();
        long lastT = System.nanoTime();
        double velocity = 0, rawVel = 0;

        int shotCount = 0;
        boolean trackingShot = false;
        double readyVel = 0, shotMinVel = 0;
        long shotStartMs = -100000;
        double lastDip = 0, lastRecoveryMs = 0;
        StringBuilder shotLog = new StringBuilder();

        double voltage = battery.getVoltage();
        long lastVoltageMs = 0;
        long loopStart = System.nanoTime();

        while (opModeIsActive()) {
            for (LynxModule hub : hubs) hub.clearBulkCache();
            long nowMs = System.currentTimeMillis();

            // ----- velocity from encoder position -----
            long pos = launcher.getCurrentPosition();
            long t = System.nanoTime();
            double dt = (t - lastT) / 1e9;
            if (dt > 0) {
                rawVel = (pos - lastPos) / dt;
                velocity += VELOCITY_FILTER * (rawVel - velocity);
            }
            lastPos = pos;
            lastT = t;

            if (nowMs - lastVoltageMs > 250) {   // voltage reads are slow
                voltage = battery.getVoltage();
                lastVoltageMs = nowMs;
            }

            // ----- buttons -----
            if (gamepad1.a && !lastA) launcherOn = !launcherOn;
            if (gamepad1.x && !lastX) feeding = !feeding;
            if (gamepad1.y && !lastY) { shotLog.setLength(0); shotCount = 0; }
            if (gamepad1.dpad_up && !lastUp) TARGET_TPS += TARGET_STEP;
            if (gamepad1.dpad_down && !lastDown) TARGET_TPS = Math.max(0, TARGET_TPS - TARGET_STEP);
            if (gamepad1.b && !lastB) {
                if (log == null) startLog(t);
                else stopLog();
            }
            lastA = gamepad1.a; lastX = gamepad1.x; lastY = gamepad1.y; lastB = gamepad1.b;
            lastUp = gamepad1.dpad_up; lastDown = gamepad1.dpad_down;

            double target = launcherOn ? TARGET_TPS : 0;
            double error = target - velocity;
            boolean ready = launcherOn && Math.abs(error) < READY_TOLERANCE_TPS;

            // ----- feeding -----
            // With the launcher off, X just runs the intake (for loading)
            boolean runIntake = intake != null && feeding && (!GATE_FEED || !launcherOn || ready);
            if (intake != null) intake.setPower(runIntake ? INTAKE_POWER : 0);

            // ----- shot detection: speed dips well below where it was when ready -----
            if (ready) readyVel = velocity;
            if (launcherOn && !trackingShot && readyVel - velocity > SHOT_DETECT_DROP_TPS) {
                trackingShot = true;
                shotCount++;
                shotStartMs = nowMs;
                shotMinVel = velocity;
            }
            if (trackingShot) {
                shotMinVel = Math.min(shotMinVel, velocity);
                boolean timedOut = nowMs - shotStartMs > 2000;
                if (ready || timedOut || !launcherOn) {
                    lastDip = readyVel - shotMinVel;
                    lastRecoveryMs = nowMs - shotStartMs;
                    shotLog.append(String.format("#%d dip %.0f tps, %s %.0f ms\n", shotCount, lastDip,
                            ready ? "recovered in" : "NOT recovered after", lastRecoveryMs));
                    trackingShot = false;
                }
            }

            // ----- controller -----
            double power;
            if (!launcherOn) {
                power = 0;
            } else if (BANG_BANG && error > BANG_THRESHOLD_TPS) {
                power = 1.0;
            } else {
                power = kF * target + kP * error;
                if (nowMs - shotStartMs < KICK_MS) power += KICK_POWER;
                power *= NOMINAL_VOLTAGE / voltage;
            }
            power = Math.max(0, Math.min(1, power));   // never drive the launcher backwards
            launcher.setPower(power);

            // ----- telemetry -----
            long loopNow = System.nanoTime();
            double loopMs = (loopNow - loopStart) / 1e6;
            loopStart = loopNow;

            if (log != null) {
                try {
                    log.write(String.format(Locale.US,
                            "%.4f,%d,%.1f,%.1f,%.1f,%.1f,%.4f,%.3f,%d,%d,%d,%d,%d,%.2f\n",
                            (t - logStartNs) / 1e9, pos, rawVel, velocity, target, error, power,
                            voltage, ready ? 1 : 0, feeding ? 1 : 0, runIntake ? 1 : 0,
                            shotCount, trackingShot ? 1 : 0, loopMs));
                    logRows++;
                } catch (IOException e) {
                    panels.debug("Log write failed: " + e.getMessage());
                    stopLog();
                }
            }

            panels.addData("target", target);
            panels.addData("velocity", velocity);
            panels.addData("error", error);
            panels.addData("power", power);
            panels.addData("voltage", voltage);
            panels.addData("ready", ready);
            panels.addData("feeding", feeding);
            panels.addData("lastDip", lastDip);
            panels.addData("lastRecoveryMs", lastRecoveryMs);
            panels.addData("loopMs", loopMs);
            panels.debug(log != null ? "RECORDING " + logName + " (" + logRows + " rows), B to stop"
                    : (logName.isEmpty() ? "Not recording (B to start)" : "Saved " + logName));
            for (String line : shotLog.toString().split("\n")) if (!line.isEmpty()) panels.debug(line);
            panels.update(telemetry);   // sends to Panels and the Driver Station
        }

        stopLog();
        launcher.setPower(0);
        if (intake != null) intake.setPower(0);
    }

    /** Opens a new CSV file and writes the current settings into its header. */
    private void startLog(long nowNs) {
        try {
            File folder = new File(LOG_FOLDER);
            if (!folder.exists() && !folder.mkdirs()) throw new IOException("can't create " + LOG_FOLDER);
            logName = "launcher_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".csv";
            log = new BufferedWriter(new FileWriter(new File(folder, logName)));
            logStartNs = nowNs;
            logRows = 0;
            String[][] settings = {
                    {"motor", LAUNCH_MOTOR_NAME}, {"reversed", String.valueOf(LAUNCH_MOTOR_REVERSED)},
                    {"target_tps", String.valueOf(TARGET_TPS)}, {"kF", String.valueOf(kF)},
                    {"kP", String.valueOf(kP)}, {"bang_bang", String.valueOf(BANG_BANG)},
                    {"bang_threshold_tps", String.valueOf(BANG_THRESHOLD_TPS)},
                    {"nominal_voltage", String.valueOf(NOMINAL_VOLTAGE)},
                    {"kick_power", String.valueOf(KICK_POWER)}, {"kick_ms", String.valueOf(KICK_MS)},
                    {"ready_tolerance_tps", String.valueOf(READY_TOLERANCE_TPS)},
                    {"shot_detect_drop_tps", String.valueOf(SHOT_DETECT_DROP_TPS)},
                    {"velocity_filter", String.valueOf(VELOCITY_FILTER)},
                    {"gate_feed", String.valueOf(GATE_FEED)}, {"intake_power", String.valueOf(INTAKE_POWER)},
                    {"started", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date())},
            };
            for (String[] kv : settings) log.write("# " + kv[0] + "=" + kv[1] + "\n");
            log.write("t_s,pos_ticks,raw_vel_tps,vel_tps,target_tps,error_tps,power,voltage,"
                    + "ready,feeding,intake_on,shot,in_shot,loop_ms\n");
        } catch (IOException e) {
            log = null;
            logName = "";
            telemetry.addLine("Couldn't start log: " + e.getMessage());
        }
    }

    private void stopLog() {
        if (log == null) return;
        try {
            log.close();
        } catch (IOException ignored) {
        }
        log = null;
    }
}
