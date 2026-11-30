# Changelog

## Unreleased

- safety numbers with `NumericFingerprintGenerator` (60 digits + scannable QR code part)

## 0.1.0

First version, uses libsignal 0.106.0. Android + JVM.

- keys (normal + kyber), pre keys and KeyHelper (incl. `generatePreKeyUpload`)
- 1:1 chats with SessionBuilder / SessionCipher
- group chats with GroupSessionBuilder / GroupCipher
- store interfaces + in memory stores for testing
