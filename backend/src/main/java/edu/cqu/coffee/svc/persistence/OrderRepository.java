package edu.cqu.coffee.svc.persistence;

import edu.cqu.coffee.biz.order.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class OrderRepository {
    private final JdbcTemplate db;
    public OrderRepository(JdbcTemplate db) { this.db=db; }
    private final RowMapper<Order> mapper=(r,n)->{
        Order o=new Order(); o.orderNo=r.getString("order_no"); o.clientId=r.getString("client_id");
        o.idemKey=r.getString("idem_key"); o.draftHash=r.getString("draft_hash"); o.snapshot=r.getString("snapshot");
        o.totalFee=r.getInt("total_fee"); o.quantity=r.getInt("quantity"); o.state=Order.State.valueOf(r.getString("state"));
        o.message=r.getString("message"); o.createdAt=r.getLong("created_at"); o.expiresAt=r.getLong("expires_at");
        o.updatedAt=r.getLong("updated_at"); long paid=r.getLong("paid_at"); o.paidAt=r.wasNull()?null:paid;
        o.pickup=r.getString("pickup"); return o;
    };
    public Optional<Order> byIdem(String client,String key) { return db.query("SELECT * FROM coffee_orders WHERE client_id=? AND idem_key=?",mapper,client,key).stream().findFirst(); }
    public Order get(String no,boolean lock) { return db.query("SELECT * FROM coffee_orders WHERE order_no=?"+(lock?" FOR UPDATE":""),mapper,no).stream().findFirst().orElseThrow(()->new BusinessException("NOT_FOUND","订单不存在",org.springframework.http.HttpStatus.NOT_FOUND)); }
    public Order owned(String no,String client,boolean lock) { Order o=get(no,lock); if(!o.clientId.equals(client)) throw new BusinessException("NOT_FOUND","订单不存在",org.springframework.http.HttpStatus.NOT_FOUND); return o; }
    public void save(Order o) { db.update("INSERT INTO coffee_orders(order_no,client_id,idem_key,draft_hash,snapshot,total_fee,quantity,state,message,created_at,expires_at,updated_at,paid_at,pickup) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",o.orderNo,o.clientId,o.idemKey,o.draftHash,o.snapshot,o.totalFee,o.quantity,o.state.name(),o.message,o.createdAt,o.expiresAt,o.updatedAt,o.paidAt,o.pickup); }
    public void update(Order o) { db.update("UPDATE coffee_orders SET state=?,message=?,updated_at=?,paid_at=? WHERE order_no=?",o.state.name(),o.message,o.updatedAt,o.paidAt,o.orderNo); }
    public List<String> dueOrders() { return db.queryForList("SELECT order_no FROM coffee_orders WHERE state IN ('PAYMENT_PROCESSING','CANCEL_PENDING','COMPENSATING','PAID','MAKING') OR (state IN ('PENDING_PAYMENT','PAYMENT_FAILED') AND expires_at<?) ORDER BY updated_at LIMIT 25",String.class,System.currentTimeMillis()); }
    public record Attempt(String payNo,String orderNo,int number,int fee,String state,String transactionId,long createdAt,long nextCheckAt,boolean cancelRequested) {}
    public Optional<Attempt> attempt(String no) { return db.query("SELECT * FROM payment_attempts WHERE order_no=? ORDER BY attempt_no DESC LIMIT 1",(r,n)->new Attempt(r.getString("pay_no"),r.getString("order_no"),r.getInt("attempt_no"),r.getInt("request_fee"),r.getString("state"),r.getString("transaction_id"),r.getLong("created_at"),r.getLong("next_check_at"),r.getBoolean("cancel_requested")),no).stream().findFirst(); }
    public Attempt createAttempt(Order o,int fee) {
        int n=attempt(o.orderNo).map(a->a.number()+1).orElse(1); String payNo="P"+UUID.randomUUID().toString().replace("-", "").substring(0,27); long now=System.currentTimeMillis();
        db.update("INSERT INTO payment_attempts VALUES(?,?,?,?,?,?,?,?,?,?,?)",payNo,o.orderNo,n,fee,"PROCESSING",null,"",now,now,now+30_000,false);
        return attempt(o.orderNo).orElseThrow();
    }
    public void updateAttempt(Attempt a,String state,String transaction,String code,long next,boolean cancel) { db.update("UPDATE payment_attempts SET state=?,transaction_id=?,error_code=?,updated_at=?,next_check_at=?,cancel_requested=? WHERE pay_no=?",state,transaction,code,System.currentTimeMillis(),next,cancel,a.payNo()); }
    public record Task(String orderNo,String state,int attempts,Long startedAt,long nextRunAt) {}
    public Optional<Task> task(String no) { return db.query("SELECT * FROM device_tasks WHERE order_no=?",(r,n)->{ long s=r.getLong("started_at"); Long start=r.wasNull()?null:s; return new Task(r.getString("order_no"),r.getString("state"),r.getInt("attempts"),start,r.getLong("next_run_at")); },no).stream().findFirst(); }
    public boolean machineBusy() { return db.queryForObject("SELECT COUNT(*) FROM coffee_orders WHERE state='MAKING'",Integer.class)>0; }
    public void createTask(String no) { db.update("INSERT INTO device_tasks VALUES(?,?,?,NULL,?,?)",no,"QUEUED",0,System.currentTimeMillis(),System.currentTimeMillis()); }
    public void updateTask(String no,String state,int attempts,Long start,long next) { db.update("UPDATE device_tasks SET state=?,attempts=?,started_at=?,next_run_at=?,updated_at=? WHERE order_no=?",state,attempts,start,next,System.currentTimeMillis(),no); }
}
