package edu.cqu.coffee.biz.order;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.concurrent.*;
import java.io.IOException;

@Component
public class OrderEvents {
    private final ConcurrentHashMap<String,CopyOnWriteArrayList<SseEmitter>> streams=new ConcurrentHashMap<>();
    public SseEmitter subscribe(String no,Models.OrderView initial) {
        var emitter=new SseEmitter(180_000L);
        var list=streams.computeIfAbsent(no,k->new CopyOnWriteArrayList<>());
        if(list.size()>=8) throw new BusinessException("TOO_MANY_STREAMS","连接过多，请稍后刷新");
        list.add(emitter);
        Runnable remove=()->{list.remove(emitter); if(list.isEmpty()) streams.remove(no,list);};
        emitter.onCompletion(remove); emitter.onTimeout(()->{remove.run(); emitter.complete();}); emitter.onError(e->remove.run());
        send(emitter,initial); return emitter;
    }
    public void publish(String no,Models.OrderView view) {
        var list=streams.get(no); if(list!=null) for(var e:list) if(!send(e,view)) list.remove(e);
    }
    private boolean send(SseEmitter e,Models.OrderView value) {
        try { e.send(SseEmitter.event().name("order").data(value)); return true; }
        catch(IOException|IllegalStateException ex) { e.complete(); return false; }
    }
}
