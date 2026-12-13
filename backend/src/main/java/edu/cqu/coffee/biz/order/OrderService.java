package edu.cqu.coffee.biz.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.cqu.coffee.biz.order.Models.*;
import edu.cqu.coffee.svc.persistence.OrderRepository;
import edu.cqu.coffee.svc.persistence.OrderRepository.Attempt;
import edu.cqu.coffee.svc.paygw.PaymentGateway;
import edu.cqu.coffee.svc.paygw.PaymentGateway.*;
import edu.cqu.coffee.svc.device.DeviceCommandClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.DuplicateKeyException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;

/** Single backend instance, serialized order commands; no DB transaction spans a payment HTTP call. */
@Service
public class OrderService {
    private final OrderRepository repo;
    private final RecipePriceService recipes;
    private final PaymentGateway payment;
    private final DeviceCommandClient device;
    private final TransactionTemplate tx;
    private final ObjectMapper json;
    private final OrderEvents events;
    public OrderService(OrderRepository repo,RecipePriceService recipes,PaymentGateway payment,DeviceCommandClient device,
                        TransactionTemplate tx,ObjectMapper json,OrderEvents events) {
        this.repo=repo; this.recipes=recipes; this.payment=payment; this.device=device; this.tx=tx; this.json=json; this.events=events;
    }
    private <T> T transaction(Supplier<T> work) { return tx.execute(s->work.get()); }
    private String encode(Object value) { try { return json.writeValueAsString(value); } catch(Exception e) { throw new IllegalStateException(e); } }
    private Snapshot snapshot(Order o) { try { return json.readValue(o.snapshot,Snapshot.class); } catch(Exception e) { throw new IllegalStateException("订单快照损坏",e); } }
    public synchronized OrderView create(String client,String key,Draft draft) {
        String hash;
        try { hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(encode(draft).getBytes(StandardCharsets.UTF_8))); }
        catch(Exception e) { throw new IllegalStateException(e); }
        var existing=repo.byIdem(client,key);
        if(existing.isPresent()) return existing(existing.get(),hash);
        var priced=recipes.checkAndPrice(draft);
        Order o=Order.createOrder(client,key,hash,encode(priced),Math.multiplyExact(priced.unitPrice(),priced.quantity()),priced.quantity());
        try { transaction(()->{repo.save(o);return null;}); }
        catch(DuplicateKeyException e) { return existing(repo.byIdem(client,key).orElseThrow(),hash); }
        return view(o);
    }
    private OrderView existing(Order o,String hash) {
        if(!o.draftHash.equals(hash)) throw new BusinessException("IDEMPOTENCY_CONFLICT","相同提交标识不能用于不同的订单内容");
        return view(o);
    }
    public synchronized OrderView get(String no,String client) {
        Order o=repo.owned(no,client,false);
        if(o.payable() && o.expiresAt<=System.currentTimeMillis()) expire(o);
        return view(repo.owned(no,client,false));
    }
    public synchronized OrderView pay(String no,String client,String authCode) {
        Order o=repo.owned(no,client,false);
        if(!o.payable()) return view(o);
        if(o.expiresAt<=System.currentTimeMillis()) {expire(o);return view(repo.get(no,false));}
        Snapshot item=snapshot(o);
        recipes.checkAndPrice(new Draft(item.recipeId(),item.size(),item.sweetness(),item.temperature(),item.extras().stream().map(Option::id).toList(),item.quantity()));
        payment.ensureReady();
        Attempt attempt=transaction(()->{
            Order locked=repo.owned(no,client,true); locked.beginPayment();repo.update(locked);
            return repo.createAttempt(locked,payment.requestFee(locked.totalFee));
        });
        emit(no);
        Result result=payment.pay(attempt.payNo(),attempt.fee(),authCode,item.recipeName());
        resolve(no,attempt,result);
        return view(repo.get(no,false));
    }
    public synchronized OrderView cancel(String no,String client) {
        Order o=repo.owned(no,client,false);
        if(!o.cancellable()) {
            if(o.state==Order.State.CANCELLED || o.state==Order.State.EXPIRED || o.state==Order.State.REFUNDED) return view(o);
            throw new BusinessException("CANNOT_CANCEL","订单已开始处理，当前无法取消");
        }
        var attempt=repo.attempt(no);
        if(attempt.isEmpty() || attempt.get().state().equals("FAILED") || attempt.get().state().equals("REVERSED")) {
            transaction(()->{Order locked=repo.get(no,true);locked.move(Order.State.CANCELLED,"订单已取消");repo.update(locked);return null;});
        } else {
            transaction(()->{
                Order locked=repo.get(no,true);
                locked.move(locked.paidAt!=null?Order.State.COMPENSATING:Order.State.CANCEL_PENDING,"正在确认并撤销支付，请稍候");repo.update(locked);
                repo.task(no).ifPresent(t->repo.updateTask(no,"CANCELLED",t.attempts(),t.startedAt(),Long.MAX_VALUE));
                var a=repo.attempt(no).orElseThrow();repo.updateAttempt(a,a.state(),a.transactionId(),"",0,true);return null;
            });
            processPayment(no);
        }
        emit(no); return view(repo.get(no,false));
    }
    private void expire(Order o) {
        transaction(()->{Order locked=repo.get(o.orderNo,true);if(locked.payable()) {locked.move(Order.State.EXPIRED,"订单已超时，请重新点单");repo.update(locked);}return null;}); emit(o.orderNo);
    }
    private void resolve(String no,Attempt expected,Result result) {
        transaction(()->{
            Order o=repo.get(no,true);Attempt a=repo.attempt(no).orElseThrow();
            if(!a.payNo().equals(expected.payNo()) || a.state().equals("REVERSED")) return null;
            if(result.status()==Status.SUCCESS) {
                if(a.state().equals("SUCCESS")) {
                    if(o.state==Order.State.CANCEL_PENDING) {o.move(Order.State.COMPENSATING,"已确认支付，正在办理原路退回");repo.update(o);}
                    return null;
                }
                repo.updateAttempt(a,"SUCCESS",result.transactionId(),"",System.currentTimeMillis()+3000,a.cancelRequested());
                if(o.state==Order.State.CANCEL_PENDING || o.state==Order.State.COMPENSATING || a.cancelRequested()) {
                    o.move(Order.State.COMPENSATING,"已确认支付，正在办理原路退回");
                } else {
                    o.pay(); repo.createTask(no);
                }
                repo.update(o);
            } else if(result.status()==Status.FAILED || result.status()==Status.REVERSED) {
                if(a.state().equals("SUCCESS") && result.status()==Status.FAILED) {
                    repo.updateAttempt(a,a.state(),a.transactionId(),"INCONSISTENT_PAYMENT_STATE",System.currentTimeMillis()+3000,true);
                    return null;
                }
                repo.updateAttempt(a,result.status()==Status.REVERSED?"REVERSED":"FAILED",a.transactionId(),result.code(),Long.MAX_VALUE,a.cancelRequested());
                boolean compensation=o.state==Order.State.COMPENSATING;
                if(o.state==Order.State.CANCEL_PENDING || compensation) o.move(compensation?Order.State.REFUNDED:Order.State.CANCELLED,compensation?"款项已原路退回，请重新点单":"订单已取消");
                else if(o.state==Order.State.PAYMENT_PROCESSING) o.move(o.expiresAt<=System.currentTimeMillis()?Order.State.EXPIRED:Order.State.PAYMENT_FAILED,"支付未完成，可重新点单或重试");
                repo.update(o);
            } else {
                repo.updateAttempt(a,a.state(),a.transactionId(),result.code(),System.currentTimeMillis()+3000,a.cancelRequested());
            }
            return null;
        }); emit(no);
    }
    private void processPayment(String no) {
        Order o=repo.get(no,false);var optional=repo.attempt(no);if(optional.isEmpty())return;Attempt a=optional.get();
        if(a.nextCheckAt()>System.currentTimeMillis())return;
        if(o.state==Order.State.COMPENSATING || o.state==Order.State.CANCEL_PENDING) {
            long earliest=a.createdAt()+15_000;
            if(System.currentTimeMillis()<earliest) {
                transaction(()->{repo.updateAttempt(a,a.state(),a.transactionId(),"WAIT_BEFORE_REVERSE",earliest,true);return null;});
                return;
            }
            Result check=payment.query(a.payNo(),a.fee());
            if(check.status()==Status.REVERSED || (check.status()==Status.FAILED && !a.state().equals("SUCCESS"))) {
                resolve(no,a,check);return;
            }
            if(check.status()==Status.SUCCESS)resolve(no,a,check);
            Result result=payment.reverse(a.payNo());
            resolve(no,a,result); return;
        }
        if(o.state!=Order.State.PAYMENT_PROCESSING)return;
        Result result=payment.query(a.payNo(),a.fee());resolve(no,a,result);
        o=repo.get(no,false);
        if(o.state==Order.State.PAYMENT_PROCESSING && System.currentTimeMillis()>=o.expiresAt) {
            transaction(()->{
                Order locked=repo.get(no,true);locked.move(Order.State.CANCEL_PENDING,"支付结果仍在确认，正在安全撤销");repo.update(locked);
                Attempt current=repo.attempt(no).orElseThrow();repo.updateAttempt(current,current.state(),current.transactionId(),"",0,true);return null;
            }); emit(no);
        }
    }
    public synchronized void tick() {
        for(String no:repo.dueOrders()) {
            try {
                Order o=repo.get(no,false);
                if(o.payable())expire(o);
                else if(Set.of(Order.State.PAYMENT_PROCESSING,Order.State.CANCEL_PENDING,Order.State.COMPENSATING).contains(o.state))processPayment(no);
                else if(o.state==Order.State.PAID)dispatch(no);
                else if(o.state==Order.State.MAKING)advance(no);
                emit(no);
            } catch(Exception e) {
                // Keep persisted state for retry. Never log payment bodies, authorization codes or credentials.
                org.slf4j.LoggerFactory.getLogger(OrderService.class).warn("订单后台处理暂缓：{} ({})",no,e.getClass().getSimpleName());
            }
        }
    }
    private void dispatch(String no) {
        var task=repo.task(no).orElseThrow(); if(task.nextRunAt()>System.currentTimeMillis())return;
        // One simulated machine makes one order at a time.
        if(repo.machineBusy())return;
        int tries=task.attempts()+1;
        if(device.dispatch(no,tries)) {
            transaction(()->{Order o=repo.get(no,true);o.startMaking();repo.update(o);repo.updateTask(no,"MAKING",tries,System.currentTimeMillis(),0);return null;});
        } else if(tries<2) {
            transaction(()->{repo.updateTask(no,"QUEUED",tries,null,System.currentTimeMillis()+1500);return null;});
        } else {
            transaction(()->{
                Order o=repo.get(no,true);o.move(Order.State.COMPENSATING,"设备暂时无法接单，正在办理原路退回");repo.update(o);repo.updateTask(no,"FAILED",tries,null,Long.MAX_VALUE);
                var a=repo.attempt(no).orElseThrow();repo.updateAttempt(a,a.state(),a.transactionId(),"DEVICE_REJECT",0,true);return null;
            });
        }
    }
    private void advance(String no) {
        Order o=repo.get(no,false);var task=repo.task(no).orElseThrow();
        if(task.startedAt()!=null && device.progress(task.startedAt(),o.quantity).completed()) {
            transaction(()->{Order locked=repo.get(no,true);locked.complete();repo.update(locked);repo.updateTask(no,"COMPLETED",task.attempts(),task.startedAt(),Long.MAX_VALUE);return null;});
        }
    }
    private void emit(String no) {events.publish(no,view(repo.get(no,false)));}
    public OrderView view(Order o) {
        int percent=o.state==Order.State.COMPLETED?100:0,remaining=0;String stage=o.state==Order.State.PAID?"等待制作":"准备原料";
        var task=repo.task(o.orderNo);
        if(o.state==Order.State.MAKING && task.isPresent() && task.get().startedAt()!=null) {
            var p=device.progress(task.get().startedAt(),o.quantity);percent=p.percent();remaining=p.remainingSeconds();stage=p.stage();
        }
        return new OrderView(o.orderNo,snapshot(o),o.totalFee,o.state,o.message,o.createdAt,o.expiresAt,o.pickup,percent,remaining,stage,o.payable() && o.expiresAt>System.currentTimeMillis(),o.cancellable(),payment.configured(),payment.demoMode());
    }
}
