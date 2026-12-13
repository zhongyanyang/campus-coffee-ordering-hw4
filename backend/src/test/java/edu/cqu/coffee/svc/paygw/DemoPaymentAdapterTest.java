package edu.cqu.coffee.svc.paygw;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DemoPaymentAdapterTest {
    private final DemoPaymentAdapter adapter = new DemoPaymentAdapter();

    @Test void completesLocallyWithoutChargingAndKeepsBusinessAmount() {
        assertTrue(adapter.configured());
        assertTrue(adapter.demoMode());
        assertEquals(2100, adapter.requestFee(2100));
        var result = adapter.pay("order-1", 2100, "123456789012345678", "拿铁");
        assertEquals(PaymentGateway.Status.SUCCESS, result.status());
        assertTrue(result.transactionId().startsWith("DEMO-"));
        assertEquals(PaymentGateway.Status.SUCCESS, adapter.query("order-1", 2100).status());
        assertEquals(PaymentGateway.Status.REVERSED, adapter.reverse("order-1").status());
    }
}
