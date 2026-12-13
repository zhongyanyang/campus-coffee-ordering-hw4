package edu.cqu.coffee.biz.order;

import java.time.Instant;
import java.util.UUID;

public class Order {
    public enum State { PENDING_PAYMENT, PAYMENT_PROCESSING, PAYMENT_FAILED, PAID, MAKING, COMPLETED,
                        CANCEL_PENDING, CANCELLED, EXPIRED, COMPENSATING, REFUNDED }
    public String orderNo, clientId, idemKey, draftHash, snapshot, message, pickup;
    public int totalFee, quantity;
    public State state;
    public long createdAt, expiresAt, updatedAt;
    public Long paidAt;

    public static Order createOrder(String clientId, String key, String hash, String snapshot, int total, int quantity) {
        Order o=new Order(); o.orderNo="C"+UUID.randomUUID().toString().replace("-", "").substring(0,25);
        o.clientId=clientId; o.idemKey=key; o.draftHash=hash; o.snapshot=snapshot; o.totalFee=total; o.quantity=quantity;
        o.createdAt=Instant.now().toEpochMilli(); o.updatedAt=o.createdAt; o.expiresAt=o.createdAt+120_000;
        o.state=State.PENDING_PAYMENT; o.message="订单已准备好，完成支付后为你制作"; o.pickup="A3"; return o;
    }
    public boolean payable() { return state==State.PENDING_PAYMENT || state==State.PAYMENT_FAILED; }
    public boolean cancellable() { return payable() || state==State.PAYMENT_PROCESSING || state==State.PAID || state==State.CANCEL_PENDING; }
    public void beginPayment() { require(payable()); move(State.PAYMENT_PROCESSING,"正在确认支付，请稍候"); }
    public void pay() {
        require(state==State.PAYMENT_PROCESSING); paidAt=System.currentTimeMillis(); move(State.PAID,"支付成功，正在准备制作");
    }
    public void startMaking() { require(state==State.PAID); move(State.MAKING,"正在为你制作"); }
    public void complete() { require(state==State.MAKING); move(State.COMPLETED,"制作完成，请取走你的咖啡"); }
    public void move(State next, String text) { state=next; message=text; updatedAt=System.currentTimeMillis(); }
    private void require(boolean condition) { if(!condition) throw new BusinessException("INVALID_STATE","订单状态已变化，请刷新后重试"); }
}
