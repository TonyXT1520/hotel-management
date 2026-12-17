# Nap bien tu .env roi chay app. Khong in gia tri secret ra man hinh.
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([A-Z_]+)\s*=\s*(.*)$') {
        Set-Item -Path "env:$($matches[1])" -Value $matches[2]
    }
}
.\mvnw.cmd spring-boot:run
