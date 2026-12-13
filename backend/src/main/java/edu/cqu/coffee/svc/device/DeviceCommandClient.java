package edu.cqu.coffee.svc.device;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Restart-safe simulator: acknowledged tasks and start times are persisted by the application. */
@Component
public class DeviceCommandClient {
    private final String mode;
    private final int duration;
    public DeviceCommandClient(@Value("${coffee.device.mode:NORMAL}") String mode,
                               @Value("${coffee.device.duration-seconds:30}") int duration) {
        if(!java.util.Set.of("NORMAL","REJECT","FAIL_ONCE").contains(mode)) throw new IllegalArgumentException("未知设备模拟模式");
        this.mode=mode; this.duration=Math.max(2,duration);
    }
    public boolean dispatch(String orderNo,int attempt) {
        return !mode.equals("REJECT") && !(mode.equals("FAIL_ONCE") && attempt==1);
    }
    public int durationSeconds(int quantity) { return duration*quantity; }
    public record Progress(int percent,int remainingSeconds,String stage,boolean completed) {}
    public Progress progress(long startedAt,int quantity) {
        int seconds=durationSeconds(quantity); long elapsed=Math.max(0,(System.currentTimeMillis()-startedAt)/1000);
        int percent=(int)Math.min(100,elapsed*100/seconds); int remaining=(int)Math.max(0,seconds-elapsed);
        String stage=percent<20?"准备原料":percent<65?"研磨与萃取":percent<90?"加奶与调味":"出杯待取";
        return new Progress(percent,remaining,stage,percent==100);
    }
}
