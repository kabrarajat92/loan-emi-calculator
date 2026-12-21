package com.loanwise.api.calculation;

import java.util.List;

public record HistoryPage(List<HistoryItem> items, int page, int size, int totalPages, long totalItems) {
}
