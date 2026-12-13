package edu.cqu.coffee.biz.order;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
@ConditionalOnProperty(name="coffee.jobs-enabled",havingValue="true",matchIfMissing=true)
public class OrderJobs {
    private final OrderService service;
    public OrderJobs(OrderService service) {this.service=service;}
    @Scheduled(fixedDelay=1000) public void run() {service.tick();}
}
