
package com.example.demo.tracking;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class TrackingSseService {

    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>>
            emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long orderId) {

        SseEmitter emitter = new SseEmitter(0L);

        emitters.computeIfAbsent(
                orderId,
                key -> new CopyOnWriteArrayList<>()
        ).add(emitter);

        emitter.onCompletion(() -> remove(orderId, emitter));
        emitter.onTimeout(() -> remove(orderId, emitter));
        emitter.onError(error -> remove(orderId, emitter));

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("connected")
                            .data("Subscribed to order " + orderId)
            );
        } catch (IOException | IllegalStateException exception) {
            remove(orderId, emitter);
            emitter.completeWithError(exception);
        }

        return emitter;
    }

    public void sendEtaUpdate(Long orderId, EtaResponse etaResponse) {

        List<SseEmitter> subscribers = emitters.get(orderId);

        if (subscribers == null) {
            return;
        }

        for (SseEmitter emitter : subscribers) {
            try {
                emitter.send(
                        SseEmitter.event()
                                .name("eta-update")
                                .data(etaResponse)
                );
            } catch (IOException | IllegalStateException exception) {
                remove(orderId, emitter);
            }
        }
    }

    private void remove(Long orderId, SseEmitter emitter) {

        List<SseEmitter> subscribers = emitters.get(orderId);

        if (subscribers != null) {
            subscribers.remove(emitter);

            if (subscribers.isEmpty()) {
                emitters.remove(orderId, subscribers);
            }
        }
    }
}
