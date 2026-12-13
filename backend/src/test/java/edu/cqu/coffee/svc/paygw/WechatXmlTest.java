package edu.cqu.coffee.svc.paygw;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class WechatXmlTest {
    @Test void knownOfficialMd5Signature(){
        var m=new HashMap<String,String>();m.put("appid","wxd930ea5d5a258f4f");m.put("mch_id","10000100");m.put("device_info","1000");m.put("body","test");m.put("nonce_str","ibuaiVcKdpRxkhJA");
        assertEquals("9A0A8659F005D6984697E2CA0A9CF3B7",WechatXml.sign(m,"192006250b4c09247ec02edce69f6a2d"));
    }
    @Test void roundTripAndSignatureTampering(){
        var m=new HashMap<>(Map.of("body","咖啡<&\"'","total_fee","1"));m.put("sign",WechatXml.sign(m,"secret"));
        assertEquals(m,WechatXml.read(WechatXml.write(m)));assertTrue(WechatXml.valid(m,"secret"));
        m.put("total_fee","2");assertFalse(WechatXml.valid(m,"secret"));
    }
    @Test void rejectsEntitiesAndDuplicateFields(){
        assertThrows(IllegalArgumentException.class,()->WechatXml.read("<!DOCTYPE xml [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><xml><x>&x;</x></xml>"));
        assertThrows(IllegalArgumentException.class,()->WechatXml.read("<xml><a>1</a><a>2</a></xml>"));
    }
    @Test void rejectsMismatchedAmountOrMerchant() throws Exception {
        var p=new PaymentProperties("app","mch","","key","","",1,"",1000,"WECHAT_SANDBOX");var adapter=new PaymentAdapter(p);
        var r=new HashMap<>(Map.of("return_code","SUCCESS","result_code","SUCCESS","appid","app","mch_id","mch","out_trade_no","pay","transaction_id","wx","total_fee","1"));
        r.put("sign",WechatXml.sign(r,"key"));assertEquals(PaymentGateway.Status.SUCCESS,adapter.interpret(r,"pay",1,false).status());
        assertEquals(PaymentGateway.Status.UNKNOWN,adapter.interpret(r,"pay",2,false).status());
        r.put("mch_id","other");r.put("sign",WechatXml.sign(r,"key"));assertEquals(PaymentGateway.Status.UNKNOWN,adapter.interpret(r,"pay",1,false).status());
    }
    @Test void queryInterpretsSignedStatesAndRequiresCorrectOrder() throws Exception {
        var adapter=new PaymentAdapter(new PaymentProperties("app","mch","","key","","",1,"",1000,"WECHAT_SANDBOX"));
        var r=new HashMap<>(Map.of("return_code","SUCCESS","result_code","SUCCESS","appid","app","mch_id","mch","out_trade_no","pay","trade_state","USERPAYING"));
        r.put("sign",WechatXml.sign(r,"key"));assertEquals(PaymentGateway.Status.PENDING,adapter.interpret(r,"pay",1,true).status());
        r.put("trade_state","PAYERROR");r.put("sign",WechatXml.sign(r,"key"));assertEquals(PaymentGateway.Status.FAILED,adapter.interpret(r,"pay",1,true).status());
        r.put("trade_state","REVOKED");r.put("sign",WechatXml.sign(r,"key"));assertEquals(PaymentGateway.Status.REVERSED,adapter.interpret(r,"pay",1,true).status());
        assertEquals(PaymentGateway.Status.UNKNOWN,adapter.interpret(r,"different",1,true).status());
        r.put("trade_state","REFUND");r.put("sign",WechatXml.sign(r,"key"));assertEquals(PaymentGateway.Status.PENDING,adapter.interpret(r,"pay",1,true).status());
    }
    @Test void noCredentialsFailsClosed(){
        var adapter=new PaymentAdapter(new PaymentProperties("","","","","","",1,"",1000,"WECHAT_SANDBOX"));
        assertFalse(adapter.configured());assertThrows(edu.cqu.coffee.biz.order.BusinessException.class,adapter::ensureReady);
    }
}
