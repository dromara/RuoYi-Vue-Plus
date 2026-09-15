# 加密（ruoyi-common-encrypt）

## 落库加密

- `@EncryptField` + Mybatis 加解密拦截器；开关 `mybatis-encryptor.enable`（**当前 false**，即未启用）。
- ⚠️ `mybatis-encryptor.algorithm` 默认值是 `BASE64`（只是编码，不是加密）→ **启用必须显式改 AES/SM4 并配 `password` 密钥**；密钥为空会在启动时直接抛异常。
- ⚠️ 解密时按**查询结果的实际类型**去取注解字段 → `selectVo*` 场景下注解要加在 **VO** 上；写入路径加在实体上。加错位置的症状是「读出来还是密文」。
- `ENC_` 前缀机制对存量明文零影响，但**存量明文不会被自动加密**；**种子 SQL 无法触发加密** → 凭据不进种子脚本。

## 传输层加密

- `@ApiEncrypt` + `CryptoFilter`（`api-decrypt`）是**传输层**加解密，与落库加密无关，不要混为一谈。
- `EncryptUtils` 可复用。
