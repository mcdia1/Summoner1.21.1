# Checkpoint

- 上游 main 5972042a900176ce118993269e047df818faf03a，目标 mcdia1/Summoner1.21.1 的 main，上一轮 ef6caabaab490711bd294c5ac2dcd65adc9027c9。当前提交用 git log -1 查看。
- A0 已审计，A1 注册层在执行首次编译。委托方已允许源码编译。继续禁止打包模组和启动游戏，资源等上传后处理。旧版静态检查记录仅适用于上一轮。
- A2 第一批 PORT_DONE_UNVERIFIED。EngenderTeam 与 Nexudium 实现队伍索引、主世界 SavedData 和 NBT 双长整型 UUID 兼容，加入单元测试源码。按要求先上传再编译。
- 下一批接入登录同步和断线清理，再核对旧版压缩 NBT 导入。上游 MAC 2.5 的版本证据为 Mrbt0907/Minecraft-Adventures-Core 的 cc6e470bac91a76fd1677b10a67526db1dc1cad4。未复制旧库代码或资源。
- 第一批队伍持久化已保存为 3625609。第二批 PORT_DONE_UNVERIFIED，接入只发往客户端的 NexudiumSync、服务端登录与启动事件、客户端原子替换和断线清理。下一步编译、核验分页传输和存档测试。
- 第二批 e339556 已推送。JDK 21.0.13.1 下主源码 compileJava 通过，测试源码因缺少 Minecraft 与 Netty 类路径失败。第三批为测试源集接入 ModDevGradle 依赖和旧版 engender/nexudium.dat 只读导入，待重跑。
- 第三批 f5780c2 执行 clean compileJava test 成功，11 项测试全通过。第四批 PORT_DONE_UNVERIFIED，新增本模组使用的定向对话、翻译键与客户端 HUD 队列，资源仍待上传。下一步核实新代码编译与对话测试。
- 第四批 4f58688 干净编译成功，15 项测试通过。第五批已写入音乐切换、优先级与阶段选择，先上传后验证。Boss 实体类本身尚未接入。
- 第五批 8bd4c1b 干净编译成功，18 项测试通过。第六批引入 Vec3 几何、BeamHitbox 与追踪运动公式，待编译。对应实体和渲染调用仍需后续接入。
