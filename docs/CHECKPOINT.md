# Checkpoint

- 原始分支 main，提交 5972042a900176ce118993269e047df818faf03a，见[分支与权利范围](BASELINE.md)。
- 工作仓库 mcdia1/Summoner1.21.1，分支 main。初始 2821a00，依赖 20d1849，静态清单 2e33981，构建配置 9fef1fe02171efa5c386644958aec195f3c3e935。Java 注册层 70acfa80fcb9f6eb30040af2094e161c1146caba。最新检查记录的提交用 git log -1 -- docs/CHECKPOINT.md 查看。
- A0 完成静态盘点。A1 已编写 [Java 入口和注册骨架](MIGRATION_REPORT.md)，PORT_DONE_UNVERIFIED。78 个声音事件、7 个自定义属性、3 条游戏规则均只覆盖注册层。实体、物品、方块和 GUI 尚待实现。
- OpenJDK 21.0.13，初始剩余磁盘约 7.5 GiB。没有运行编译、打包和游戏启动命令，无退出码或编译诊断。保持此限制，见[验证记录](BUILD_REPORT.md)。
- 已知差异包括游戏规则注册时机、资源 ID 大小写与属性命名空间。原资源 WAITING_RESOURCE，[缺口表](audit/unmatched.tsv)列出 47 个未匹配路径。授权已由委托方确认，衍生实现的具体分发条件待补。
- A1 静态核查已完成，python tools/check_port.py 退出码 0。后续批次 A2 从 [MAC 接口](DEPENDENCY_REPORT.md) 开始，优先核实 NexudiumServer、NetworkReciever、FileUtil 对应的存档与同步协议。未证实的外部语义继续标记 BLOCKED。
