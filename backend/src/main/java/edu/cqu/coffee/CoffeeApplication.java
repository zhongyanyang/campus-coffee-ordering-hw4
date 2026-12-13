package edu.cqu.coffee;
import edu.cqu.coffee.svc.paygw.PaymentProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(PaymentProperties.class)
public class CoffeeApplication {
    public static void main(String[] args) { SpringApplication.run(CoffeeApplication.class, args); }
}
