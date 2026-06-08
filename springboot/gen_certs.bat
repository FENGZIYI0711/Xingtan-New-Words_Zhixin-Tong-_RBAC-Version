@echo off
echo === 1. Generate server keystore ===
keytool -genkeypair -alias server -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore src\main\resources\keystore.p12 -validity 3650 -dname "CN=localhost, OU=ClassProject, O=XingTan, L=Beijing, ST=Beijing, C=CN" -storepass changeit -keypass changeit

echo === 2. Generate client certificate ===
keytool -genkeypair -alias client -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore client.p12 -validity 3650 -dname "CN=admin001, OU=Admin, O=XingTan, L=Beijing, ST=Beijing, C=CN" -storepass changeit -keypass changeit

echo === 3. Export client cert ===
keytool -exportcert -alias client -keystore client.p12 -storetype PKCS12 -storepass changeit -file client.cer

echo === 4. Import client cert to server truststore ===
keytool -importcert -alias client -keystore src\main\resources\truststore.p12 -storetype PKCS12 -storepass changeit -file client.cer -noprompt

echo === DONE ===
echo Files:
echo   src\main\resources\keystore.p12   - server key (HTTPS)
echo   src\main\resources\truststore.p12 - trust store (verify client)
echo   client.p12                        - client cert (import to browser, pwd: changeit)
echo   client.cer                        - client cert (public export)
