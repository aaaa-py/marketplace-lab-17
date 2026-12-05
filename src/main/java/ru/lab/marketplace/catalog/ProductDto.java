package ru.lab.marketplace.catalog;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public final class ProductDto {
    private ProductDto() {}

    public record Write(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 2000) String description,
            @NotBlank @Size(max = 80) String category,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal price,
            @NotBlank @Size(max = 40) String version) {}

    public record View(long id, String name, String description, String category,
                       BigDecimal price, String version) {}

    public record AddFile(
            @NotBlank @Size(max = 255) String fileName,
            @NotBlank @Size(max = 100) String fileType,
            @NotBlank @Size(max = 2048) @URL(protocol = "https") String url) {}

    public record FileView(long id, long productId, String fileName, String fileType) {}

    public record DownloadFile(long id, String fileName, String fileType, String url) {}
}
