# 构建与验证记录

**A1 · 静态检查。尚未编译。** 委托方明确禁止编译、打包 JAR 和启动 Minecraft，优先于指南的默认命令。未执行 Gradle、javac、客户端、服务端或自动构建。compileJava、build、runClient、runServer 均无退出码、日志或警告统计。A8 未开始。

## 版本来源

| 项目 | 固定值及依据 |
|---|---|
| 环境 | java -version 返回 OpenJDK 21.0.13。目标 toolchain 21 |
| 模板 | [NeoForgeMDKs/MDK-1.21.1-ModDevGradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle/tree/6440947d1b46d8eab8a29258ab3be4d3bbf43caf)，MIT |
| 游戏与映射 | 1.21.1，使用默认 Mojang mappings。未启用额外 Parchment 层。官方 client_mappings 的 SHA-1 与版本清单一致，为 2244b6f072256667bcd9a73df124d6c58de77992 |
| NeoForge | [21.1.268 POM](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268.pom) 与 sources 返回 HTTP 200。POM 指向 1.21.1-20240808.144430 的 NeoForm，声明 LGPL 2.1 |
| ModDevGradle | [2.0.150 插件标记](https://maven.neoforged.net/releases/net/neoforged/moddev/net.neoforged.moddev.gradle.plugin/2.0.150/net.neoforged.moddev.gradle.plugin-2.0.150.pom) 和 [实现 POM](https://maven.neoforged.net/releases/net/neoforged/moddev-gradle/2.0.150/moddev-gradle-2.0.150.pom) 均返回 HTTP 200。项目主线许可证为 LGPL 2.1 |
| Gradle | 9.2.1，官方 [发行版 SHA-256](https://services.gradle.org/distributions/gradle-9.2.1-bin.zip.sha256) 固定在 wrapper properties。未运行 Gradle 版本检查 |

仓库保留 MDK 启动脚本并加入校验步骤，见 licenses。MDK 快照的 wrapper 二进制哈希与 9.2.1 官方值不同，因此不复制该二进制。首次实际使用脚本时，POSIX 端通过 curl、sha256sum 或 shasum，Windows 端通过 PowerShell 获取并核验 Gradle 官方 v9.2.1 wrapper。后续也验证本地文件。原始上游二进制字节流已与[官方校验值](https://services.gradle.org/distributions/gradle-9.2.1-wrapper.jar.sha256)比对，一致。仓库不跟踪 JAR。Windows 脚本尚未执行。

## 检查边界

POSIX 启动脚本和校验脚本经 sh -n 检查。按 gradle.properties 展开元数据后可由 TOML 解析器读取，mod ID 为 ageofminecraft，游戏范围 [1.21.1]，NeoForge 范围 [21.1.268,21.2)。这是文件级检查，未通过 Gradle 实际解析完整依赖图或执行 processResources。运行行为、服务器隔离、Iris 和 Sodium 兼容性均未验证。
