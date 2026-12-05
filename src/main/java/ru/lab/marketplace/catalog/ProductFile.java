package ru.lab.marketplace.catalog;

record ProductFile(long id, long productId, String fileName, String fileType, String url) {
    ProductDto.FileView view() {
        return new ProductDto.FileView(id, productId, fileName, fileType);
    }

    ProductDto.DownloadFile download() {
        return new ProductDto.DownloadFile(id, fileName, fileType, url);
    }
}
