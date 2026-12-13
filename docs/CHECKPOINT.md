# Checkpoint

- 上游 The-Engender-Mod 的 main 固定为 5972042a900176ce118993269e047df818faf03a。参考的 MAC 2.5 快照为 cc6e470bac91a76fd1677b10a67526db1dc1cad4，未分发旧库。授权已由委托方确认，具体衍生实现许可条件待补。
- 目标仓库 mcdia1/Summoner1.21.1，main。已验证源码提交 cd09543f92d6df158c42a94b8247cf70398af4c4。文档检查点可用 git log -1 -- docs/CHECKPOINT.md 定位。
- 保留先按批次推送源码，再编译的顺序。仅编译和独立单元测试，禁止打包模组、启动游戏。原始资源等待上传，WAITING_RESOURCE。
- A0 静态审计完成。A1 与 A2 已写入部分 COMPILE_PASS。六批源码为 3625609 队伍索引与持久化、e339556 分页同步、f5780c2 旧队伍文件导入与测试类路径、4f58688 对话与翻译、8bd4c1b 音乐和 cd09543 向量几何。详见[对应关系与差异](MIGRATION_REPORT.md)。
- 最近执行 `./gradlew clean compileJava test --max-workers=4 --console=plain --stacktrace`，退出 0，21 项单元测试通过。使用 JDK 21.0.13.1，Gradle 9.2.1，NeoForge 21.1.268。无已知未解决编译错误，[构建报告](BUILD_REPORT.md)记录首次失败与修复。
- A2 整体仍为 IN_PROGRESS。下次先核对 EntityFriendlyCreature、EntityEvoker、EngenderEventHandler、EntityDarkness、EntityDarkProjectile 中的反射调用和 ItemManaCollector 的 Baubles 槽位。未知语义保持 BLOCKED。A3 从 EntityFriendlyCreature 的所有权、数据同步及 NBT 开始，首个普通生物选 EntityChicken。
- 69 项旧实体均未完成移植。对话、Boss 主题、向量工具等尚需相应实体调用。完整玩法、客户端渲染、声音、联机、旧世界升级及 Iris/Sodium 均未运行验证。
