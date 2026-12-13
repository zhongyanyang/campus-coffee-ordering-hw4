package edu.cqu.coffee.svc.paygw;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix="coffee.payment")
public record PaymentProperties(String appId,String merchantId,String apiV2Key,String sandboxKey,
                                String certificatePath,String certificatePassword,int testFee,
                                String negativeTest,int requestTimeoutMs,String mode) {}
