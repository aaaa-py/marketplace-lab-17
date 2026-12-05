package ru.lab.marketplace.purchases;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.lab.marketplace.catalog.ProductDto;

public final class PurchaseDto {
    private PurchaseDto() {}

    public record NewCustomer(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email) {}

    public record CustomerView(long id, String name, String email) {}

    public record Create(@NotNull @Positive Long customerId, @NotNull @Positive Long productId) {}

    public record View(long id, long customerId, long productId, BigDecimal price,
                       OffsetDateTime purchasedAt, String status) {}

    public record AccessView(long id, long purchaseId, long customerId, long productId,
                             OffsetDateTime grantedAt, List<ProductDto.DownloadFile> files) {}
}
