#!/bin/sh
# Khởi tạo CSDL LibraryDB (chỉ chạy script khi CSDL chưa tồn tại => không mất dữ liệu khi `docker compose up` lại).
# Lưu ý: sqlcmd cần cờ -I (QUOTED_IDENTIFIER ON) vì script có chỉ mục lọc (filtered index).
SQLCMD="/opt/mssql-tools18/bin/sqlcmd -C -S db -U sa -P $DB_PASSWORD"
EXISTS=$($SQLCMD -h -1 -W -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.databases WHERE name = N'LibraryDB'" | tr -d '[:space:]')
if [ "$EXISTS" = "0" ]; then
  echo ">> Tạo CSDL LibraryDB và nạp dữ liệu mẫu..."
  $SQLCMD -I -b -i /database/LibraryDB.sql && echo ">> Xong."
else
  echo ">> LibraryDB đã tồn tại, bỏ qua."
fi
