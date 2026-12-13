# 构建与验证记录

**局部 COMPILE_PASS**。验证对象为 [cd09543f92d6df158c42a94b8247cf70398af4c4](https://github.com/mcdia1/Summoner1.21.1/commit/cd09543f92d6df158c42a94b8247cf70398af4c4)。21 个生产 Java 文件和 6 个测试文件编译成功。21 项 JUnit 测试全部通过，失败、错误、跳过均为零。仓库尚未包含原模组的全部功能。A8 和资源适配均未开始。

## 编译记录

按新的执行范围先推送源码，再执行干净编译和独立单元测试。未运行 build、jar、runClient、runServer，未启动 Minecraft。ModDevGradle 会在本地缓存中准备编译所需的游戏依赖和中间文件。没有生成模组发行包，也未跟踪二进制文件。

```sh
./gradlew clean compileJava test --max-workers=4 --console=plain --stacktrace
```

| 检查点 | 结果 | 诊断 |
|---|---|---|
| 首次尝试 | 退出 1 | 系统只有 Java 21 运行时，缺少 javac。下载并校验 Temurin JDK 21.0.13.1 后指定 JAVA_HOME |
| 首次 clean compileJava | 退出 0 | 7 分 2 秒，包括 NeoForm 首次准备。依赖准备期间新增队伍源码，以下按已推送提交重新干净编译 |
| e339556 | 退出 1 | 主源码成功，compileTestJava 缺少 net.minecraft 与 Netty 依赖。通过 addModdingDependenciesTo(sourceSets.test) 修正测试类路径 |
| f5780c2 | 退出 0 | 11 项测试通过，含压缩存档读写与损坏回退 |
| 4f58688 | 退出 0 | 15 项测试通过，含对话编解码、显示队列和翻译键 |
| 8bd4c1b | 退出 0 | 18 项测试通过，含音乐优先级、阵营和阶段 |
| cd09543 | 退出 0 | 9 秒。21 项测试通过，新增向量距离、端点与追踪计算 |

最后一次命令输出 BUILD SUCCESSFUL，6 个可执行任务全部执行，未见 javac 警告或错误。首次 NeoForm 依赖反编译工具的日志中有泛型签名与重复处理警告。最后一轮读取 build/test-results/test 下的 6 份 JUnit XML，NexudiumTest 5 项、LegacyTeamsTest 3 项、NexudiumSyncTest 3 项、DialogueTest 4 项、BossThemeTest 3 项、VectorMigrationTest 3 项。检查所有目标源码均有对应的 class 文件，processResources 仅展开必需的模组元数据。

## 版本来源

| 项目 | 固定值及依据 |
|---|---|
| 环境 | Linux amd64，编译采用 Eclipse Temurin 21.0.13.1+2，javac 21.0.13.1 |
| 模板 | [NeoForgeMDKs/MDK-1.21.1-ModDevGradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle/tree/6440947d1b46d8eab8a29258ab3be4d3bbf43caf)，MIT |
| 游戏与映射 | 1.21.1，使用默认 Mojang mappings。未启用额外 Parchment 层。官方 client_mappings 的 SHA-1 与版本清单一致，为 2244b6f072256667bcd9a73df124d6c58de77992 |
| NeoForge | [21.1.268 POM](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268.pom) 与 sources 返回 HTTP 200。POM 指向 1.21.1-20240808.144430 的 NeoForm，声明 LGPL 2.1 |
| ModDevGradle | [2.0.150 插件标记](https://maven.neoforged.net/releases/net/neoforged/moddev/net.neoforged.moddev.gradle.plugin/2.0.150/net.neoforged.moddev.gradle.plugin-2.0.150.pom) 和 [实现 POM](https://maven.neoforged.net/releases/net/neoforged/moddev-gradle/2.0.150/moddev-gradle-2.0.150.pom) 均返回 HTTP 200。项目主线许可证为 LGPL 2.1 |
| Gradle | 9.2.1，官方 [发行版 SHA-256](https://services.gradle.org/distributions/gradle-9.2.1-bin.zip.sha256) 固定在 wrapper properties。实际 Gradle 启动版本为 9.2.1 |

仓库保留 MDK 启动脚本并加入校验步骤，见 licenses。MDK 快照的 wrapper 二进制哈希与 9.2.1 官方值不同，因此不复制该二进制。首次实际使用脚本时，POSIX 端通过 curl、sha256sum 或 shasum，Windows 端通过 PowerShell 获取并核验 Gradle 官方 v9.2.1 wrapper。后续也验证本地文件。原始上游二进制字节流已与[官方校验值](https://services.gradle.org/distributions/gradle-9.2.1-wrapper.jar.sha256)比对，一致。仓库不跟踪 JAR。Windows 脚本尚未执行。

## 首轮静态检查（历史）

POSIX 启动脚本和校验脚本经 sh -n 检查。按 gradle.properties 展开元数据后可由 TOML 解析器读取，mod ID 为 ageofminecraft，游戏范围 [1.21.1]，NeoForge 范围 [21.1.268,21.2)。后续编译已执行 processResources，解析输出与静态检查一致。运行行为、服务器隔离、Iris 和 Sodium 兼容性均未验证。

## A1 源码检查

检查对象为 main 的 `70acfa80fcb9f6eb30040af2094e161c1146caba` 中的生产源码。检查脚本使用 [A0 的 Python 依赖](../tools/requirements.txt)，无需运行 Gradle。

| 静态检查 | 结果 |
|---|---|
| `python tools/check_port.py` | 退出码 0。5 个目标 Java 文件的语法树无错误。TOML 模板展开、78 个声音 ID、7 个属性名、3 个规则名、15 个注册表绑定与基线检查通过 |
| `python tools/audit.py ../reference` | 退出码 0。固定快照重扫结果可复现。另直接从上游读取 850 份文件，逐项比对 SHA-256 一致 |
| `sh -n gradlew`、`sh -n gradle/wrapper/prepare.sh` | 均为 0，仅解析语法 |
| 类型名核查 | 将 28 个不同的 net.* 导入与官方 mappings、NeoForge 21.1.268、FML loader 4.0.45 和 bus 8.0.5 的源码条目比较，均找到对应类型 |
| 接口抽查 | 检查了 DeferredRegister 的两个注册重载、DeferredHolder 的 Holder 接口、EntityAttributeCreationEvent.put、GameRules 访问器与 NeoForge 对注册方法的可见性调整、事件排队方法及 SoundEvent 工厂 |

上述比较不检查 Java 重载解析、泛型推断或运行时加载顺序。未运行 Windows 脚本，未验证发行版下载和启动。首轮的静态结果已由上方分批编译记录补充。
