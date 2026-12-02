package com.bank.repository;

import com.bank.entity.Wallet;
import com.bank.repository.dto.StatementView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    String SQL_STATEMENT_BASE = """
        SELECT
            transfer_id AS statement_id,
            'transfer' AS type,
            transfer_value AS statement_value,
            wallet_receiver_id AS wallet_receiver,
            wallet_sender_id AS wallet_sender,
            transfer_date_time AS statement_date_time
        FROM tb_transfers
        WHERE wallet_receiver_id = ?1
           OR wallet_sender_id = ?1

        UNION ALL

        SELECT
            deposit_id AS statement_id,
            'deposit' AS type,
            deposit_value AS statement_value,
            wallet_id AS wallet_receiver,
            CAST(NULL AS UUID) AS wallet_sender,
            deposit_date_time AS statement_date_time
        FROM tb_deposits
        WHERE wallet_id = ?1

        UNION ALL

        SELECT
            withdrawal_id AS statement_id,
            'withdrawal' AS type,
            withdrawal_value AS statement_value,
            wallet_id AS wallet_receiver,
            CAST(NULL AS UUID) AS wallet_sender,
            withdrawal_date_time AS statement_date_time
        FROM tb_withdrawals
        WHERE wallet_id = ?1
        """;

    String SQL_STATEMENT =
            SQL_STATEMENT_BASE +
                    """
                    ORDER BY statement_date_time DESC
                    """;

    String SQL_COUNT_STATEMENT =
            """
            SELECT COUNT(*)
            FROM (
            """ +
                    SQL_STATEMENT_BASE +
                    """
                    ) total
                    """;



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
    Page<StatementView> findStatement(UUID walletId, PageRequest pageRequest);
}
