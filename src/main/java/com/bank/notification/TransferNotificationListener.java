package com.bank.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TransferNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(TransferNotificationListener.class);

    private final NotificationService notificationService;

    public TransferNotificationListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * A notificacao so e iniciada depois do commit da transferencia.
     * A falha do canal de notificacao nao desfaz a movimentacao financeira.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTransferCompleted(TransferCompletedEvent event) {
        try {
            notificationService.notifyTransferCompleted(event);
        } catch (Exception exception) {
            // Simulacao: registra a falha. Retentativas persistentes exigiriam
            // outbox ou fila com politica de retry.
            log.error("Falha ao notificar transferencia {}", event.transferId(), exception);
        }
    }
}
