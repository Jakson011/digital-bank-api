package com.bank.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LoggingNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationService.class);

    @Override
    public void notifyTransferCompleted(TransferCompletedEvent event) {
        log.info(
                "Transfer notification completed successfully. transferId={}, sender={}, receiver={}, amount={}",
                event.transferId(),
                event.senderWalletId(),
                event.receiverWalletId(),
                event.amount()
        );

    }
}
