# Checkpoint

- 上游 main 固定在 5972042a900176ce118993269e047df818faf03a，分支比较见 [基线](BASELINE.md)。
- 目标 main 起点 2821a00a614fa59704e53ed48d075e0adc9092a0。当前快照提交以 git log -1 为准。
- A0 已完成静态盘点。基线与依赖报告提交 20d18494dabdab502dd6aff5c68ef72fac4a089b。已解析 425 个源文件和 850 个资源条目，见 [源码清单](SOURCE_INVENTORY.md)，尚无已迁移的玩法类。
- 未执行编译、打包或启动，无退出码或编译诊断。初始环境为 OpenJDK 21.0.13，约 7.5 GiB 可用。
- MAC 协议细节、授权条件待核对。原美术、音频与数据未导入，WAITING_RESOURCE。
- A0 快照 2e339816cdac37c53afe32866557d50d717cf6e8。A1 IN_PROGRESS，已加入 [构建配置与元数据](BUILD_REPORT.md)。下一步建立 Java 入口、事件与注册表。
