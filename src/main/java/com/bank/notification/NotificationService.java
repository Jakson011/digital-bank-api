package com.bank.notification;

public interface NotificationService {
    void notifyTransferCompleted(TransferCompletedEvent event);
}
