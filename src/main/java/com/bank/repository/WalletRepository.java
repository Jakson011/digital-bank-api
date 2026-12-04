package com.bank.repository;

import com.bank.entity.Wallet;
import com.bank.repository.dto.StatementView;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    String SQL_STATEMENT_BASE = """
    SELECT
        t.transfer_id AS statement_id,
        'transfer' AS type,
        t.transfer_value AS statement_value,
        t.wallet_receiver_id AS wallet_receiver,
        t.wallet_sender_id AS wallet_sender,
        receiver.name AS wallet_receiver_name,
        sender.name AS wallet_sender_name,
        t.transfer_date_time AS statement_date_time
    FROM tb_transfers t
    INNER JOIN tb_wallets receiver
        ON receiver.wallet_id = t.wallet_receiver_id
    INNER JOIN tb_wallets sender
        ON sender.wallet_id = t.wallet_sender_id
    WHERE t.wallet_receiver_id = ?1
       OR t.wallet_sender_id = ?1

    UNION ALL

    SELECT
        d.deposit_id AS statement_id,
        'deposit' AS type,
        d.deposit_value AS statement_value,
        d.wallet_id AS wallet_receiver,
        CAST(NULL AS UUID) AS wallet_sender,
        w.name AS wallet_receiver_name,
        CAST(NULL AS VARCHAR) AS wallet_sender_name,
        d.deposit_date_time AS statement_date_time
    FROM tb_deposits d
    INNER JOIN tb_wallets w
        ON w.wallet_id = d.wallet_id
    WHERE d.wallet_id = ?1

    UNION ALL

    SELECT
        wd.withdrawal_id AS statement_id,
        'withdrawal' AS type,
        wd.withdrawal_value AS statement_value,
        wd.wallet_id AS wallet_receiver,
        CAST(NULL AS UUID) AS wallet_sender,
        w.name AS wallet_receiver_name,
        CAST(NULL AS VARCHAR) AS wallet_sender_name,
        wd.withdrawal_date_time AS statement_date_time
    FROM tb_withdrawals wd
    INNER JOIN tb_wallets w
        ON w.wallet_id = wd.wallet_id
    WHERE wd.wallet_id = ?1
    """;

    String SQL_STATEMENT = SQL_STATEMENT_BASE
            + " ORDER BY statement_date_time DESC";

    String SQL_COUNT_STATEMENT =
            "SELECT COUNT(*) FROM (" + SQL_STATEMENT_BASE + ") total";

//    String SQL_STATEMENT_BASE = """
//        SELECT
//            transfer_id AS statement_id,
//            'transfer' AS type,
//            transfer_value AS statement_value,
//            wallet_receiver_id AS wallet_receiver,
//            wallet_sender_id AS wallet_sender,
//            transfer_date_time AS statement_date_time
//        FROM tb_transfers
//        WHERE wallet_receiver_id = ?1
//           OR wallet_sender_id = ?1
//
//        UNION ALL
//
//        SELECT
//            deposit_id AS statement_id,
//            'deposit' AS type,
//            deposit_value AS statement_value,
//            wallet_id AS wallet_receiver,
//            CAST(NULL AS UUID) AS wallet_sender,
//            deposit_date_time AS statement_date_time
//        FROM tb_deposits
//        WHERE wallet_id = ?1
//
//        UNION ALL
//
//        SELECT
//            withdrawal_id AS statement_id,
//            'withdrawal' AS type,
//            withdrawal_value AS statement_value,
//            wallet_id AS wallet_receiver,
//            CAST(NULL AS UUID) AS wallet_sender,
//            withdrawal_date_time AS statement_date_time
//        FROM tb_withdrawals
//        WHERE wallet_id = ?1
//        """;
//
//    String SQL_STATEMENT =
//            SQL_STATEMENT_BASE +
//                    """
//                    ORDER BY statement_date_time DESC
//                    """;
//
//    String SQL_COUNT_STATEMENT =
//            """
//            SELECT COUNT(*)
//            FROM (
//            """ +
//                    SQL_STATEMENT_BASE +
//                    """
//                    ) total
//                    """;



    Optional<Wallet> findByCpfOrEmail(String cpf, String email);

    /**
     * Bloqueia as contas durante a transferencia. A ordenacao por ID
     * reduz o risco de deadlock quando transferencias concorrentes envolvem
     * as mesmas contas em sentidos opostos.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.walletId in :walletIds order by w.walletId")
    List<Wallet> findAllByWalletIdsForUpdate(@Param("walletIds") Collection<UUID> walletIds);


//    @Query(
//            value = SQL_STATEMENT,
//            countQuery = SQL_COUNT_STATEMENT,
//            nativeQuery = true
//    )
//    Page<StatementView> findStatement(
//            UUID walletId,
//            Pageable pageable
//    );

    @Query(value = SQL_STATEMENT,
            countQuery = SQL_COUNT_STATEMENT,
            nativeQuery = true)
    Page<StatementView> findStatement(UUID walletId, Pageable pageable);
}
