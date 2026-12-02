package com.bank.controller.dto;

import java.util.List;

public record StatementDto(WalletDto wallet,
                           List<StatementItemDto> statementItemDtos,
                           PaginationDto paginationDto
                           ) {
}
