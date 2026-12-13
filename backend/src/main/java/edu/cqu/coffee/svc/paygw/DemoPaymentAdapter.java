package edu.cqu.coffee.svc.paygw;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnProperty(prefix="coffee.payment", name="mode", havingValue="DEMO", matchIfMissing=true)
public class DemoPaymentAdapter implements PaymentGateway {
    public boolean configured() { return true; }
    public boolean demoMode() { return true; }
    public void ensureReady() {}
    public int requestFee(int businessTotalFee) { return businessTotalFee; }
    public Result pay(String payNo, int fee, String authCode, String description) {
        return new Result(Status.SUCCESS, "DEMO-" + UUID.randomUUID(), "DEMO_SUCCESS");
    }
    public Result query(String payNo, int fee) {
        return new Result(Status.SUCCESS, "DEMO-" + payNo, "DEMO_SUCCESS");
    }
    public Result reverse(String payNo) {
        return new Result(Status.REVERSED, null, "DEMO_REVERSED");
    }
}
