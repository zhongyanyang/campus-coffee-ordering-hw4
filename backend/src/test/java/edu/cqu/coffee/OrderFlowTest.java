package edu.cqu.coffee;

import edu.cqu.coffee.biz.order.*;
import edu.cqu.coffee.biz.order.Order;
import edu.cqu.coffee.biz.order.Models.*;
import edu.cqu.coffee.svc.paygw.*;
import edu.cqu.coffee.svc.paygw.PaymentGateway.*;
import edu.cqu.coffee.svc.device.DeviceCommandClient;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderFlowTest {
    @Autowired OrderService service;
    @Autowired RecipePriceService recipes;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc http;
    @MockitoBean PaymentGateway payment;
    @MockitoBean DeviceCommandClient device;
    String client;
    final String code="123456789012345678";
    Draft draft(){return new Draft("latte","large","半糖","热",List.of("oat"),1);}
    OrderView create(){return service.create(client,UUID.randomUUID().toString(),draft());}
    void due(String no){db.update("UPDATE payment_attempts SET next_check_at=0,created_at=created_at-20000 WHERE order_no=?",no);db.update("UPDATE device_tasks SET next_run_at=0 WHERE order_no=?",no);}
    @BeforeEach void setup(){
        db.update("DELETE FROM device_tasks");db.update("DELETE FROM payment_attempts");db.update("DELETE FROM coffee_orders");client=UUID.randomUUID().toString();
        reset(payment,device);when(payment.configured()).thenReturn(true);when(payment.requestFee(anyInt())).thenReturn(1);
        when(payment.pay(anyString(),eq(1),eq(code),anyString())).thenAnswer(inv->new Result(Status.SUCCESS,"WX"+UUID.randomUUID(),""));
        when(payment.query(anyString(),eq(1))).thenReturn(new Result(Status.SUCCESS,"WX"+UUID.randomUUID(),""));
        when(payment.reverse(anyString())).thenReturn(new Result(Status.REVERSED,null,""));
        when(device.dispatch(anyString(),anyInt())).thenReturn(true);
        when(device.progress(anyLong(),anyInt())).thenReturn(new DeviceCommandClient.Progress(45,1,"研磨与萃取",false));
    }
    @Test void pricingAndIdempotency(){
        String key=UUID.randomUUID().toString();var a=service.create(client,key,draft());var b=service.create(client,key,draft());
        assertEquals(2100,a.totalFee());assertEquals(a.orderNo(),b.orderNo());
        assertThrows(BusinessException.class,()->service.create(client,key,new Draft("latte","medium","半糖","热",List.of(),1)));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM coffee_orders",Integer.class));
    }
    @Test void rejectsSoldOutAndInvalidRecipeOptions(){
        assertThrows(BusinessException.class,()->recipes.checkAndPrice(new Draft("tea-latte","medium","无糖","热",List.of(),1)));
        assertThrows(BusinessException.class,()->recipes.checkAndPrice(new Draft("chocolate","medium","无糖","冰",List.of(),1)));
        assertThrows(BusinessException.class,()->recipes.checkAndPrice(new Draft("latte","medium","无糖","热",List.of("oat","oat"),1)));
    }
    @Test void completeFlowIsPersistentAndOnlyDispatchesOnce(){
        var o=create();var paid=service.pay(o.orderNo(),client,code);assertEquals(Order.State.PAID,paid.state());
        service.pay(o.orderNo(),client,code);verify(payment,times(1)).pay(anyString(),anyInt(),anyString(),anyString());
        service.tick();assertEquals(Order.State.MAKING,service.get(o.orderNo(),client).state());
        service.tick();verify(device,times(1)).dispatch(eq(o.orderNo()),anyInt());
        when(device.progress(anyLong(),anyInt())).thenReturn(new DeviceCommandClient.Progress(100,0,"出杯待取",true));
        service.tick();assertEquals(Order.State.COMPLETED,service.get(o.orderNo(),client).state());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM device_tasks",Integer.class));
        assertFalse(db.queryForList("SELECT * FROM payment_attempts").toString().contains(code));
        assertThrows(BusinessException.class,()->service.cancel(o.orderNo(),client));
    }
    @Test void unknownChargeQueriesBeforeMaking(){
        when(payment.pay(anyString(),anyInt(),anyString(),anyString())).thenReturn(Result.unknown("TIMEOUT"));
        var o=create();assertEquals(Order.State.PAYMENT_PROCESSING,service.pay(o.orderNo(),client,code).state());
        verify(device,never()).dispatch(anyString(),anyInt());due(o.orderNo());service.tick();
        assertEquals(Order.State.PAID,service.get(o.orderNo(),client).state());verify(payment).query(anyString(),eq(1));
    }
    @Test void paymentFailureCanRetryWithNewPaymentNumber(){
        when(payment.pay(anyString(),anyInt(),anyString(),anyString())).thenReturn(Result.unknown("TIMEOUT"));
        when(payment.query(anyString(),anyInt())).thenReturn(new Result(Status.FAILED,null,"PAYERROR"));
        var o=create();service.pay(o.orderNo(),client,code);due(o.orderNo());service.tick();
        assertEquals(Order.State.PAYMENT_FAILED,service.get(o.orderNo(),client).state());
        service.pay(o.orderNo(),client,code);
        assertEquals(2,db.queryForObject("SELECT COUNT(DISTINCT pay_no) FROM payment_attempts",Integer.class));
    }
    @Test void unpaidCancellationAndExpiry(){
        var o=create();assertEquals(Order.State.CANCELLED,service.cancel(o.orderNo(),client).state());verifyNoInteractions(device);
        var expired=create();db.update("UPDATE coffee_orders SET expires_at=0 WHERE order_no=?",expired.orderNo());
        assertEquals(Order.State.EXPIRED,service.get(expired.orderNo(),client).state());
        service.pay(expired.orderNo(),client,code);verify(payment,never()).pay(anyString(),anyInt(),anyString(),anyString());
    }
    @Test void cancellingUnknownPaymentRequiresConfirmedReversal(){
        when(payment.pay(anyString(),anyInt(),anyString(),anyString())).thenReturn(Result.unknown("TIMEOUT"));
        when(payment.query(anyString(),anyInt())).thenReturn(Result.unknown("QUERY_TIMEOUT"));
        when(payment.reverse(anyString())).thenReturn(Result.unknown("REVERSE_TIMEOUT"));
        var o=create();service.pay(o.orderNo(),client,code);
        assertEquals(Order.State.CANCEL_PENDING,service.cancel(o.orderNo(),client).state());
        due(o.orderNo());when(payment.reverse(anyString())).thenReturn(new Result(Status.REVERSED,null,""));service.tick();
        assertEquals(Order.State.CANCELLED,service.get(o.orderNo(),client).state());verify(device,never()).dispatch(anyString(),anyInt());
    }
    @Test void rejectedDeviceRetriesThenCompensates(){
        when(device.dispatch(anyString(),anyInt())).thenReturn(false);
        var o=create();service.pay(o.orderNo(),client,code);service.tick();due(o.orderNo());service.tick();
        assertEquals(Order.State.COMPENSATING,service.get(o.orderNo(),client).state());
        due(o.orderNo());service.tick();assertEquals(Order.State.REFUNDED,service.get(o.orderNo(),client).state());
        verify(device,times(2)).dispatch(eq(o.orderNo()),anyInt());verify(payment).reverse(anyString());
    }
    @Test void deviceRecoversOnSecondAttempt(){
        when(device.dispatch(anyString(),eq(1))).thenReturn(false);when(device.dispatch(anyString(),eq(2))).thenReturn(true);
        var o=create();service.pay(o.orderNo(),client,code);service.tick();due(o.orderNo());service.tick();
        assertEquals(Order.State.MAKING,service.get(o.orderNo(),client).state());verify(payment,never()).reverse(anyString());
    }
    @Test void missingCredentialsNeverCreatesPaymentAttempt(){
        doThrow(new BusinessException("PAYMENT_NOT_CONFIGURED","支付服务尚未配置")).when(payment).ensureReady();
        var o=create();assertThrows(BusinessException.class,()->service.pay(o.orderNo(),client,code));
        assertEquals(Order.State.PENDING_PAYMENT,service.get(o.orderNo(),client).state());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM payment_attempts",Integer.class));
    }
    @Test void otherClientsCannotReadOrders(){var o=create();assertThrows(BusinessException.class,()->service.get(o.orderNo(),UUID.randomUUID().toString()));}
    @Test void apiRejectsClientSuppliedPriceAndMalformedPayment() throws Exception {
        http.perform(post("/api/orders").header("X-Client-Id",client).header("Idempotency-Key",UUID.randomUUID().toString()).contentType("application/json")
                .content("{\"recipeId\":\"latte\",\"size\":\"medium\",\"sweetness\":\"半糖\",\"temperature\":\"热\",\"extras\":[],\"quantity\":1,\"totalFee\":1}"))
                .andExpect(status().isBadRequest());
        var o=create();http.perform(post("/api/orders/"+o.orderNo()+"/payments").header("X-Client-Id",client).contentType("application/json").content("{\"authCode\":\"123\"}"))
                .andExpect(status().isBadRequest());
    }
    @Test void oneMachineDoesNotMakeTwoOrdersTogether(){
        var a=create();var b=create();service.pay(a.orderNo(),client,code);service.pay(b.orderNo(),client,code);service.tick();
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM coffee_orders WHERE state='MAKING'",Integer.class));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM coffee_orders WHERE state='PAID'",Integer.class));
    }
    @Test void timeoutAfterActuallyPayingStillMakesCoffee(){
        when(payment.pay(anyString(),anyInt(),anyString(),anyString())).thenReturn(Result.unknown("TIMEOUT"));
        var o=create();service.pay(o.orderNo(),client,code);db.update("UPDATE coffee_orders SET expires_at=0 WHERE order_no=?",o.orderNo());
        due(o.orderNo());service.tick();assertEquals(Order.State.PAID,service.get(o.orderNo(),client).state());
        verify(payment,never()).reverse(anyString());
    }
    @Test void persistedMakingTaskRestoresProgressWithoutRedispatch(){
        var o=create();service.pay(o.orderNo(),client,code);service.tick();
        reset(device);when(device.progress(anyLong(),eq(1))).thenReturn(new DeviceCommandClient.Progress(68,1,"加奶与调味",false));
        var restored=service.get(o.orderNo(),client);assertEquals(68,restored.progress());assertEquals("加奶与调味",restored.stage());
        service.tick();verify(device,never()).dispatch(anyString(),anyInt());
    }
    @Test void repeatedPaymentConfirmationCreatesOneTask(){
        var o=create();service.pay(o.orderNo(),client,code);service.pay(o.orderNo(),client,code);service.tick();service.tick();
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM payment_attempts",Integer.class));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM device_tasks",Integer.class));
        verify(device,times(1)).dispatch(eq(o.orderNo()),anyInt());
    }
    @Test void paidButNotYetMakingCanCancelAndRefund(){
        var o=create();service.pay(o.orderNo(),client,code);due(o.orderNo());
        assertEquals(Order.State.REFUNDED,service.cancel(o.orderNo(),client).state());
        service.tick();verify(device,never()).dispatch(anyString(),anyInt());
        assertEquals("CANCELLED",db.queryForObject("SELECT state FROM device_tasks WHERE order_no=?",String.class,o.orderNo()));
    }
    @Test void cancellationQuerySuccessKeepsCompensatingUntilReverseConfirmed(){
        when(payment.pay(anyString(),anyInt(),anyString(),anyString())).thenReturn(Result.unknown("TIMEOUT"));
        when(payment.reverse(anyString())).thenReturn(Result.unknown("REVERSE_TIMEOUT"));
        var o=create();service.pay(o.orderNo(),client,code);due(o.orderNo());
        assertEquals(Order.State.COMPENSATING,service.cancel(o.orderNo(),client).state());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM device_tasks",Integer.class));
        when(payment.reverse(anyString())).thenReturn(new Result(Status.REVERSED,null,""));due(o.orderNo());service.tick();
        assertEquals(Order.State.REFUNDED,service.get(o.orderNo(),client).state());
    }
}
