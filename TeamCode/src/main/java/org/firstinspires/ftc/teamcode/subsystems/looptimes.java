package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;

public class looptimes {
    private final ElapsedTime timer = new ElapsedTime();

    private double max = 0, sum = 0, last;
    private long count = 0;

    public looptimes(Telemetry telemetry) {
        timer.reset();
    }

    public void update() {
        double ms = timer.milliseconds();
        timer.reset();
        last = ms;
        if (count > 0) {
            max = Math.max(max, ms);
            sum += ms;
        }
        count++;

    }

    public void show(Telemetry t) {
        t.addData("Loop time (ms)", "%.1f", last);
        t.addData("Loop avg", "%.1f", count > 1 ? sum / (count - 1) : 0);
        t.addData("Loop max", "%.1f", max);
    }
}
