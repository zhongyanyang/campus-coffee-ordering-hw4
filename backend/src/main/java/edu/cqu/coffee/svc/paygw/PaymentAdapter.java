package edu.cqu.coffee.svc.paygw;

import edu.cqu.coffee.biz.order.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import javax.net.ssl.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.KeyStore;
import java.time.Duration;
import java.util.*;

@Component
@ConditionalOnProperty(prefix="coffee.payment",name="mode",havingValue="WECHAT_SANDBOX")
public class PaymentAdapter implements PaymentGateway {
    private static final String HOST="https://api.mch.weixin.qq.com";
    private final PaymentProperties p;
    private volatile String sandboxKey;
    private volatile HttpClient certificateClient;
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    public PaymentAdapter(PaymentProperties p) { this.p=p; }
    public boolean configured() {
        return present(p.appId()) && present(p.merchantId()) && (present(p.apiV2Key()) || present(p.sandboxKey())) && present(p.certificatePath()) && Files.isRegularFile(Path.of(p.certificatePath()));
    }
    public boolean demoMode() { return false; }
    private boolean present(String s) { return s!=null && !s.isBlank(); }
    public void ensureReady() {
        if(!configured()) throw new BusinessException("PAYMENT_NOT_CONFIGURED","支付服务尚未配置，请联系维护人员",HttpStatus.SERVICE_UNAVAILABLE);
        if(p.testFee()<1 || (p.testFee()>3 && !present(p.negativeTest()))) throw new BusinessException("PAYMENT_CONFIG_INVALID","支付测试金额配置无效",HttpStatus.SERVICE_UNAVAILABLE);
        try { sslClient(); key(); } catch(Exception e) { throw new BusinessException("PAYMENT_UNAVAILABLE","支付服务暂不可用，请稍后重试",HttpStatus.SERVICE_UNAVAILABLE); }
    }
    public int requestFee(int businessTotalFee) { return p.testFee(); }
    private Map<String,String> base(String payNo) {
        Map<String,String> m=new LinkedHashMap<>(); m.put("appid",p.appId()); m.put("mch_id",p.merchantId());
        m.put("nonce_str",UUID.randomUUID().toString().replace("-","")); m.put("out_trade_no",payNo); return m;
    }
    private synchronized String key() throws Exception {
        if(sandboxKey!=null) return sandboxKey;
        if(present(p.sandboxKey())) return sandboxKey=p.sandboxKey();
        Map<String,String> m=new LinkedHashMap<>(); m.put("mch_id",p.merchantId()); m.put("nonce_str",UUID.randomUUID().toString().replace("-",""));
        m.put("sign",WechatXml.sign(m,p.apiV2Key()));
        var reply=post("/xdc/apiv2getsignkey/sign/getsignkey",m,false,false);
        if(!"SUCCESS".equals(reply.get("return_code")) || !p.merchantId().equals(reply.get("mch_id")) || !present(reply.get("sandbox_signkey"))) throw new IllegalStateException("仿真密钥获取失败");
        return sandboxKey=reply.get("sandbox_signkey");
    }
    public Result pay(String payNo,int fee,String authCode,String description) {
        try {
            var m=base(payNo); m.put("body",description); m.put("total_fee",Integer.toString(fee)); m.put("fee_type","CNY");
            m.put("spbill_create_ip","127.0.0.1"); m.put("auth_code",authCode); m.put("sign_type","MD5"); m.put("sign",WechatXml.sign(m,key()));
            return interpret(post("/xdc/apiv2sandbox/pay/micropay",m,false,true),payNo,fee,false);
        } catch(Exception e) { return Result.unknown("PAYMENT_TRANSPORT"); }
    }
    public Result query(String payNo,int fee) {
        try { var m=base(payNo); m.put("sign",WechatXml.sign(m,key())); return interpret(post("/xdc/apiv2sandbox/pay/orderquery",m,false,true),payNo,fee,true); }
        catch(Exception e) { return Result.unknown("QUERY_TRANSPORT"); }
    }
    public Result reverse(String payNo) {
        try {
            var m=base(payNo); m.put("sign",WechatXml.sign(m,key()));
            Map<String,String> r;
            try { r=post("/xdc/apiv2sandbox/secapi/pay/reverse",m,true,true); }
            catch(Exception primaryFailure) { r=postTo("https://api2.mch.weixin.qq.com","/xdc/apiv2sandbox/secapi/pay/reverse",m,true,true); }
            if(!verified(r)) return Result.unknown("INVALID_SIGNATURE");
            if("SUCCESS".equals(r.get("result_code")) && "N".equals(r.get("recall"))) return new Result(Status.REVERSED,null,"");
            return Result.unknown("REVERSE_PENDING");
        } catch(Exception e) { return Result.unknown("REVERSE_TRANSPORT"); }
    }
    Result interpret(Map<String,String> r,String payNo,int fee,boolean query) throws Exception {
        if(!verified(r)) return Result.unknown("INVALID_SIGNATURE");
        if(!"SUCCESS".equals(r.get("result_code"))) {
            String code=r.getOrDefault("err_code","UNKNOWN");
            if(code.equals("USERPAYING")) return new Result(Status.PENDING,null,code);
            // A failed or timed-out charge must be resolved by querying, never assumed unpaid.
            return Result.unknown(code);
        }
        if(!payNo.equals(r.get("out_trade_no"))) return Result.unknown("ORDER_MISMATCH");
        String state=query?r.getOrDefault("trade_state",""):"SUCCESS";
        if(state.equals("REVOKED") || state.equals("CLOSED")) return new Result(Status.REVERSED,null,"");
        if(state.equals("PAYERROR")) return new Result(Status.FAILED,null,"PAYERROR");
        if(!state.equals("SUCCESS")) return new Result(Status.PENDING,null,state);
        if(!Integer.toString(fee).equals(r.get("total_fee")) || !present(r.get("transaction_id"))) return Result.unknown("AMOUNT_MISMATCH");
        return new Result(Status.SUCCESS,r.get("transaction_id"),"");
    }
    private boolean verified(Map<String,String> r) throws Exception {
        return "SUCCESS".equals(r.get("return_code")) && WechatXml.valid(r,key()) && p.appId().equals(r.get("appid")) && p.merchantId().equals(r.get("mch_id"));
    }
    private Map<String,String> post(String path,Map<String,String> fields,boolean certificate,boolean negative) throws Exception {
        return postTo(HOST,path,fields,certificate,negative);
    }
    private Map<String,String> postTo(String host,String path,Map<String,String> fields,boolean certificate,boolean negative) throws Exception {
        var request=HttpRequest.newBuilder(URI.create(host+path)).timeout(Duration.ofMillis(Math.max(100,Math.min(p.requestTimeoutMs(),30000))))
                .header("Content-Type","text/xml; charset=UTF-8").POST(HttpRequest.BodyPublishers.ofString(WechatXml.write(fields)));
        if(negative && present(p.negativeTest())) {
            if(!Set.of("MICROPAY_USERPAYING","MICROPAY_TIMEOUT","MICROPAY_PAYERROR","MICROPAY_PAY_QUERY_TIMEOUT").contains(p.negativeTest())) throw new IllegalArgumentException("Unknown official negative test");
            request.header("Wechatpay-Negative-Test",p.negativeTest());
        }
        var response=(certificate?sslClient():client).send(request.build(),HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200) throw new IllegalStateException("支付服务响应错误");
        return WechatXml.read(response.body());
    }
    private synchronized HttpClient sslClient() throws Exception {
        if(certificateClient!=null) return certificateClient;
        char[] password=(present(p.certificatePassword())?p.certificatePassword():p.merchantId()).toCharArray();
        var store=KeyStore.getInstance("PKCS12");
        try(var in=Files.newInputStream(Path.of(p.certificatePath()))) { store.load(in,password); }
        var km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()); km.init(store,password);
        var ssl=SSLContext.getInstance("TLS"); ssl.init(km.getKeyManagers(),null,null); Arrays.fill(password,'\0');
        return certificateClient=HttpClient.newBuilder().sslContext(ssl).connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    }
}
