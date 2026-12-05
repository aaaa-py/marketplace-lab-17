param([string]$BaseUrl = 'http://127.0.0.1:8080')

$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

function Send-Json($Method, $Path, $Data) {
    $body = [Text.Encoding]::UTF8.GetBytes(($Data | ConvertTo-Json -Compress))
    Invoke-RestMethod -Method $Method -Uri "$BaseUrl$Path" `
        -ContentType 'application/json; charset=utf-8' -Body $body
}

$productData = @{
    name = 'Design workbook'
    description = 'A set of design exercises'
    category = 'Education'
    price = 499.90
    version = '1.0'
}
$product = Send-Json 'Post' '/api/products' $productData
$productPath = "/api/products/$($product.id)"
$catalog = [object[]](Invoke-RestMethod -Uri "$BaseUrl/api/products")
$productDetails = Invoke-RestMethod -Uri "$BaseUrl$productPath"

Send-Json 'Post' "$productPath/files" @{
    fileName = 'design-workbook.pdf'
    fileType = 'application/pdf'
    url = 'https://example.com/files/design-workbook.pdf'
} | Out-Null
$files = [object[]](Invoke-RestMethod -Uri "$BaseUrl$productPath/files")

$emailId = [Guid]::NewGuid().ToString('N')
$customer = Send-Json 'Post' '/api/customers' @{
    name = 'Demo customer'
    email = "demo-$emailId@example.com"
}
$customerPath = "/api/customers/$($customer.id)"
$accessBefore = [object[]](Invoke-RestMethod -Uri "$BaseUrl$customerPath/access")
$purchase = Send-Json 'Post' '/api/purchases' @{
    customerId = $customer.id
    productId = $product.id
}
$history = [object[]](Invoke-RestMethod -Uri "$BaseUrl$customerPath/purchases")

$productData.price = 599.90
$productData.version = '1.1'
$updated = Send-Json 'Put' $productPath $productData
$savedPurchase = Invoke-RestMethod -Uri "$BaseUrl/api/purchases/$($purchase.id)"

$deadline = [DateTime]::UtcNow.AddSeconds(30)
do {
    $access = @((Invoke-RestMethod -Uri "$BaseUrl$customerPath/access") |
        Where-Object { $_.purchaseId -eq $purchase.id })
    if ($access.Count -gt 0) { break }
    Start-Sleep -Milliseconds 350
} while ([DateTime]::UtcNow -lt $deadline)

if ($access.Count -ne 1 -or $access[0].files.Count -ne 1) {
    throw "Expected one access record with one file for purchase $($purchase.id)."
}
if ($accessBefore.Count -ne 0) {
    throw 'Expected no access before the purchase.'
}
if ($savedPurchase.price -ne 499.90 -or $updated.price -ne 599.90) {
    throw 'The saved purchase price or updated product price is incorrect.'
}

[ordered]@{
    catalogCount = $catalog.Count
    product = $productDetails
    files = $files
    customer = $customer
    accessBefore = $accessBefore
    purchase = $savedPurchase
    history = $history
    updatedProduct = $updated
    accessAfter = $access
} | ConvertTo-Json -Depth 8
