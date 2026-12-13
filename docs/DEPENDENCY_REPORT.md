# 依赖核查

## A0 · 初始快照

基线见 [BASELINE](BASELINE.md)。证据限于 main 的 build.gradle、README、mcmod.info、注解、导入和使用位置。未提供旧 libs 目录，不能认定本地依赖的确切二进制版本或许可。以下替代均为设计方向，未接入第三方运行库。

| 库及版本线索 | 实际证据与用途 | 目标处理及验证 |
|---|---|---|
| MAC API，README 2.5 | EngenderMod.java:40 要求 mac ≥ 2.4，mcmod.info 列出 mac，Gradle 无坐标；有直接类型引用 | IN_PROGRESS，平台原生替代的实际进度见文末，未导入旧库 |
| Baubles 1.12-1.5.2 | README；ItemManaCollector:29–56 带 Optional.Interface，但实现 IBauble 且签名用 BaubleType.TRINKET。编译需类型，运行可选性还需验证 | 隔离饰品支持，核对 1.21.1 可用的 Curios 槽位、充能、切换和无依赖加载。未锁版本或许可 |
| Bookshelf 1.12.2-2.3.585、CodeChickenLib 1.12.2-3.2.3.357 | 仅 README 列出，未发现 main 直接引用，可能由外部库使用 | 不加入新工程，取得 MAC 依赖元数据后复查传递关系 |
| LLibrary 1.7.9-1.12.2:dev | build.gradle 的 compile，未见直接 API 使用 | 先按原有 Java 模型与动画迁移，复核渲染层、UV 和动画 |
| JEI 1.12.2:4.13.1.225 | deobfCompile，未找到 JEI 插件或直接调用 | 不设为硬依赖，复核融合配方浏览需求 |
| Ice and Fire、SCP，版本未指定 | EngenderCompat:14、17 检测 iceandfire 与 scp；EntityFriendlyCreature:156 注解指向 IBlacklistedFromStatues，但 implements 列表未含它 | 仅在确认实际触发路径后迁移可选集成，核实石化豁免与缺席行为 |

历史差异：0.8 分支改用 runtime JEI，1.0 分支额外声明 runtime CodeChickenLib 3.2.3.358 与 Bookshelf 2.3.590，Baubles 行被注释。这些不能当作 main 的依赖版本。旧版第三方库均未随源树提供许可证，本轮不分发。平台随附的 Guava、Gson、Authlib、Log4j、Commons、注解和 LWJGL 引用按目标类路径逐项核对，尤其应将 GL 调用隔离到客户端。

## MAC 接口边界

| 调用入口 | 已见行为 | 替代方向与必须补证的差异 |
|---|---|---|
| DialogueManager.sendSubDialogue | EntityFriendlyCreature 死亡提示、EntityDarkness 阶段台词 | 服务器定向消息与客户端 HUD。核对颜色参数、排队、打断、时长 |
| TranslateUtil.getTranslationKey / translateServer | 动态台词键与服务器文本格式化 | Component 与翻译键，需确定变体下标、回退语言、占位符与随机分布 |
| IMusicInteractable / MusicManager | 五个实体实现死亡状态、优先级、曲目；父类客户端注册，EngenderEventHandler 另有 playMusic | 独立客户端音频控制，验证同优先级、距离、停止条件与切换世界时释放 |
| Maths.speed / distanceSq / Maths.Vec3 | 父类能量判断、EntityDarkProjectile 距离、BeamHitbox 与 RenderDarkness 端点 | 已核实速度平方对应 lengthSqr，直线距离对应 distanceTo，详见文末。末影龙引用的是模组自己的 util.Maths |
| ReflectionUtil.get/set | recentlyHit、dead、previouslyKilled；Evoker 另用 Forge ReflectionHelper 写 shieldTime | 核对死亡判定、掉落归属、龙战重置、护盾等事件时机，优先公开方法。勿沿用 SRG 字段名 |
| NetworkHandler / INetworkReciever | EngenderMod:63 注册 NetworkReciever。NexudiumServer 发送命令 0 的 NBT 给所有或指定客户端，客户端转交 NexudiumClient，服务端未定义有效入站命令 | 仅定义客户端接收的 CustomPacketPayload 和 StreamCodec，验证大小、线程切换、重连同步、拒绝非法方向 |
| FileUtil | NexudiumServer:46、52 在世界路径加载和保存压缩 NBT | 评估 SavedData，核对持久化时机、目录拼接、缺文件处理与旧档兼容 |
| MACCore / SubDialogueMessage | EntityDarkness 中仅见导入 | 无调用证据，避免臆造功能 |

A2 找到了版本号对应的历史源码，具体二进制及分发许可未确认。行为未确认项维持 BLOCKED，不以同名实现或固定返回值替代。

## 可追溯位置

[逐行导入](audit/imports.tsv)含 48 个 MAC 导入。[外部符号](audit/external.tsv)另列限定名访问、Baubles、网络发送和 Forge 反射。原始 TranslateUtil 调用有 41 处 getTranslationKey、35 处 translateServer，其中两行各含一次条件分支的两个 translateServer 表达式。反射包括 8 次 MAC 读写与 4 次 Forge findField。

## A2 · MAC 2.5 行为核对

新证据来自 [Minecraft-Adventures-Core 的历史快照](https://github.com/Mrbt0907/Minecraft-Adventures-Core/tree/cc6e470bac91a76fd1677b10a67526db1dc1cad4/src/main/java/net/endermanofdoom/mac)。build.gradle 和 MACCore 均标为 2.5，包名与 Engender 引用吻合。主线后续已更名并升级至 3.0，未把主线当作 2.5 使用。没有原始用户环境的依赖文件哈希，不能证明旧版实际装载的就是这一提交。该快照未发现明确再分发许可证，本项目未复制或内嵌 MAC 库。

| 经核对的源位置 | 接口语义和当前处理 |
|---|---|
| util/FileUtil，interfaces/INetworkReciever，network/NetworkHandler | 文件名追加 .dat，压缩 NBT，备份后缀 .bak。无目标时广播，有玩家参数时定向发送。新工程用 SavedData 持久化，客户端只接收 playToClient 方向的完整快照。协议版本 1，按页使用 UUID 与布尔标志，旧版客户端不能连接 |
| util/TranslateUtil 与 util/math/Maths | 变体数量大于一时从零到数量减一均匀选择，零用原键。旧版服务端本地格式化改用 Component.translatable 后取字符串，语言文件到位后必须重核回退和格式占位符 |
| dialogue/DialogueManager，dialogue/SubDialogueMessage，client/gui/GuiDialogue | 目标玩家接收普通或强制消息。按渲染帧逐字显示，完成后 100 帧隐藏文字、150 帧移除。Engender 的五处调用均传空精灵，仅迁移实际使用的文字与颜色参数 |
| internal/music/MusicManager，internal/music/MovingSoundEX，music/MusicEntity | 过滤失效来源、按最高优先级选择，同优先级保留最早进入者。旧版音乐以玩家为中心，不受距离衰减，增益每 tick 变化 0.01。目标实现见 client/BossMusic |
| util/math/Maths | 旧方法名有误导性。speed(x,y,z) 为三个分量的平方和，distanceSq 为两点间欧氏距离。对应 Vec3.lengthSqr 和 distanceTo。旧 Vec3 可变，现代端点改为重新赋值 |
| ReflectionUtil、Forge ReflectionHelper、Baubles | 仍需随实际实体伤害、死亡、掉落与物品逻辑验证。未引入空反射封装、旧饰品 API 或未经核对的 Curios 依赖 |

新增的 JUnit Jupiter 5.11.4 属于测试依赖，采用 EPL 2.0。ModDevGradle 将原版和 NeoForge 类路径提供给 test 源集。测试只用普通 JUnit，不启动模组加载器或 Minecraft。
