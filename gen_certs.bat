@echo off
REM ============================================
REM 生成自签名证书用于本地开发测试
REM 需要 keytool 在 PATH 中（JDK自带）
REM ============================================

echo === 1. 生成服务端密钥库（含自签名证书） ===
keytool -genkeypair -alias server -keyalg RSA -keysize 2048 -storetype PKCS12 ^
  -keystore src/main/resources/keystore.p12 -validity 3650 ^
  -dname "CN=localhost, OU=ClassProject, O=XingTan, L=Beijing, ST=Beijing, C=CN" ^
  -storepass changeit -keypass changeit

echo.
echo === 2. 生成受信任的客户端证书 ===
keytool -genkeypair -alias client -keyalg RSA -keysize 2048 -storetype PKCS12 ^
  -keystore client.p12 -validity 3650 ^
  -dname "CN=student001, OU=Student, O=XingTan, L=Beijing, ST=Beijing, C=CN" ^
  -storepass changeit -keypass changeit

echo.
echo === 3. 导出客户端证书 ===
keytool -exportcert -alias client -keystore client.p12 -storetype PKCS12 ^
  -storepass changeit -file client.cer

echo.
echo === 4. 将客户端证书导入服务端信任库 ===
keytool -importcert -alias client -keystore src/main/resources/truststore.p12 ^
  -storetype PKCS12 -storepass changeit -file client.cer -noprompt

echo.
echo === 完成！文件说明 ===
echo   src/main/resources/keystore.p12    - 服务端密钥库（用于HTTPS）
echo   src/main/resources/truststore.p12  - 服务端信任库（用于验证客户端证书）
echo   client.p12                         - 客户端证书（导入浏览器使用）
echo   client.cer                         - 客户端证书（公钥导出）
echo.
echo === 浏览器导入客户端证书 ===
echo   双击 client.p12，输入密码 changeit，导入到"个人"证书库
echo.
echo === 启动应用测试 mTLS ===
echo   设置环境变量：SERVER_SSL_ENABLED=true  SSL_CLIENT_AUTH=need
echo   访问：https://localhost:8081
