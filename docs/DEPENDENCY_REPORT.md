# A0 · 依赖核查

基线见 [BASELINE](BASELINE.md)。证据限于 main 的 build.gradle、README、mcmod.info、注解、导入和使用位置。未提供旧 libs 目录，不能认定本地依赖的确切二进制版本或许可。以下替代均为设计方向，未接入第三方运行库。

| 库及版本线索 | 实际证据与用途 | 目标处理及验证 |
|---|---|---|
| MAC API，README 2.5 | EngenderMod.java:40 要求 mac ≥ 2.4，mcmod.info 列出 mac，Gradle 无坐标；有直接类型引用 | **BLOCKED**，逐接口核实下表，不能直接导入旧库 |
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
| Maths.speed / distanceSq / Maths.Vec3 | 父类能量判断、EntityDarkProjectile 距离、BeamHitbox 与 RenderDarkness 端点 | 对照 Vec3、length、distanceToSqr 的坐标、精度、零向量。末影龙引用的是模组自己的 util.Maths |
| ReflectionUtil.get/set | recentlyHit、dead、previouslyKilled；Evoker 另用 Forge ReflectionHelper 写 shieldTime | 核对死亡判定、掉落归属、龙战重置、护盾等事件时机，优先公开方法。勿沿用 SRG 字段名 |
| NetworkHandler / INetworkReciever | EngenderMod:63 注册 NetworkReciever。NexudiumServer 发送命令 0 的 NBT 给所有或指定客户端，客户端转交 NexudiumClient，服务端未定义有效入站命令 | 仅定义客户端接收的 CustomPacketPayload 和 StreamCodec，验证大小、线程切换、重连同步、拒绝非法方向 |
| FileUtil | NexudiumServer:46、52 在世界路径加载和保存压缩 NBT | 评估 SavedData，核对持久化时机、目录拼接、缺文件处理与旧档兼容 |
| MACCore / SubDialogueMessage | EntityDarkness 中仅见导入 | 无调用证据，避免臆造功能 |

A2 需补齐上游对应 MAC 版本的接口约定及许可。行为未确认项维持 BLOCKED，不以同名实现或固定返回值替代。

## 可追溯位置

[逐行导入](audit/imports.tsv)含 48 个 MAC 导入。[外部符号](audit/external.tsv)另列限定名访问、Baubles、网络发送和 Forge 反射。原始 TranslateUtil 调用有 41 处 getTranslationKey、35 处 translateServer，其中两行各含一次条件分支的两个 translateServer 表达式。反射包括 8 次 MAC 读写与 4 次 Forge findField。
