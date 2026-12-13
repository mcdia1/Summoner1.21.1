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

## A1 源码检查

检查对象为 main 的 `70acfa80fcb9f6eb30040af2094e161c1146caba` 中的生产源码。检查脚本使用 [A0 的 Python 依赖](../tools/requirements.txt)，无需运行 Gradle。

| 静态检查 | 结果 |
|---|---|
| `python tools/check_port.py` | 退出码 0。5 个目标 Java 文件的语法树无错误。TOML 模板展开、78 个声音 ID、7 个属性名、3 个规则名、15 个注册表绑定与基线检查通过 |
| `python tools/audit.py ../reference` | 退出码 0。固定快照重扫结果可复现。另直接从上游读取 850 份文件，逐项比对 SHA-256 一致 |
| `sh -n gradlew`、`sh -n gradle/wrapper/prepare.sh` | 均为 0，仅解析语法 |
| 类型名核查 | 将 28 个不同的 net.* 导入与官方 mappings、NeoForge 21.1.268、FML loader 4.0.45 和 bus 8.0.5 的源码条目比较，均找到对应类型 |
| 接口抽查 | 检查了 DeferredRegister 的两个注册重载、DeferredHolder 的 Holder 接口、EntityAttributeCreationEvent.put、GameRules 访问器与 NeoForge 对注册方法的可见性调整、事件排队方法及 SoundEvent 工厂 |

上述比较不检查 Java 重载解析、泛型推断或运行时加载顺序。未运行 Windows 脚本，未验证发行版下载和启动。当前状态保持 PORT_DONE_UNVERIFIED，不能标记 COMPILE_PASS。
