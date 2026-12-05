package ru.lab.marketplace.purchases;

import java.time.OffsetDateTime;
import java.util.List;

import ru.lab.marketplace.catalog.ProductDto;

record ProductAccess(long id, long purchaseId, long customerId, long productId,
                     OffsetDateTime grantedAt) {
    PurchaseDto.AccessView view(List<ProductDto.DownloadFile> files) {
        return new PurchaseDto.AccessView(id, purchaseId, customerId, productId, grantedAt, files);
    }
}
