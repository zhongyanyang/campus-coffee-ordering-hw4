package edu.cqu.coffee.biz.order;

import edu.cqu.coffee.biz.order.Models.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.http.HttpStatus;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService service;
    private final RecipePriceService recipes;
    private final OrderEvents events;
    public OrderController(OrderService service,RecipePriceService recipes,OrderEvents events) {this.service=service;this.recipes=recipes;this.events=events;}
    @GetMapping("/health") public Map<String,String> health() {return Map.of("status","UP");}
    @GetMapping("/menu") public Menu menu() {return recipes.listRecipes();}
    @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED)
    public OrderView create(@RequestHeader("X-Client-Id") String client,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody Draft draft) {
        client(client);if(!key.matches("[a-zA-Z0-9-]{16,64}"))throw new BusinessException("BAD_REQUEST","提交标识无效",HttpStatus.BAD_REQUEST);
        return service.create(client,key,draft);
    }
    @GetMapping("/orders/{no}") public OrderView get(@PathVariable String no,@RequestHeader("X-Client-Id") String client) {client(client);return service.get(no,client);}
    @PostMapping("/orders/{no}/payments") public OrderView pay(@PathVariable String no,@RequestHeader("X-Client-Id") String client,@Valid @RequestBody PayRequest request) {client(client);return service.pay(no,client,request.authCode());}
    @PostMapping("/orders/{no}/cancel") public OrderView cancel(@PathVariable String no,@RequestHeader("X-Client-Id") String client) {client(client);return service.cancel(no,client);}
    @GetMapping(value="/orders/{no}/events",produces="text/event-stream")
    public SseEmitter events(@PathVariable String no,@RequestHeader("X-Client-Id") String client) {client(client);return events.subscribe(no,service.get(no,client));}
    private void client(String value) {if(!value.matches("[a-fA-F0-9-]{36}"))throw new BusinessException("BAD_REQUEST","终端标识无效",HttpStatus.BAD_REQUEST);}
}
