package com.virtualwallet.application.outbox;

import com.virtualwallet.domain.outbox.OutboxEvent;

public interface OutboxEventHandler {

    String supportedEventType();

    void handle(OutboxEvent event);
}