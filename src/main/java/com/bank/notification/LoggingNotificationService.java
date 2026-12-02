package com.bank.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Implementacao simulada para o desafio. Em producao, este componente
 * seria substituido por um adaptador de e-mail, SMS, push ou mensageria.
 */
@Service
public class LoggingNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationService.class);

    @Override
    public void notifyTransferCompleted(TransferCompletedEvent event) {
        log.info(
                "Notificacao de transferencia concluida. transferId={}, sender={}, receiver={}, amount={}",
                event.transferId(),
                event.senderWalletId(),
                event.receiverWalletId(),
                event.amount()
        );
    }
}
