# 源码迁移进度

## A1 · 工程注册层

目标包为 `io.github.mcdia1.engender`。按职责重新编写注册层，保持模组 ID、注册名与旧数据含义。以下仅覆盖 A1 的入口，未导入任何 1.12.2 源文件、资源或第三方库。具体使用许可见[基线](BASELINE.md)。

| 原入口或证据 | 现代位置 | 本批覆盖 | 状态 |
|---|---|---|---|
| EngenderMod:40–96、CommonProxy | EngenderMod、registry/EngenderRegistries | @Mod 与 mod 事件总线。已注册队伍及对话消息，其余生命周期回调和 GUI 待移植 | IN_PROGRESS |
| registry/ESound:90–175 | registry/EngenderSounds | 78 个 SoundEvent 注册，名称按[对照表](audit/sounds.tsv)小写化，变量名按事件名生成。使用可变距离，避免类初始化时解引用 Holder | COMPILE_PASS（仅注册） |
| EntityFriendlyCreature:174–180、329–345 | registry/EngenderAttributes | 六个自定义属性默认 9、范围 1–100，fittness 默认 1、范围 0.01–Double.MAX_VALUE。七项均启用同步。保留原属性名 engender.* 作为描述键，注册路径为 ageofminecraft 下的短名 | COMPILE_PASS（仅注册） |
| EngenderEventHandler:458–463 | registry/EngenderGameRules | friendlyFire、disableExpItemDrops、disableCorpses 均默认 false。延至 common setup 主队列注册，复用已有同名布尔规则 | COMPILE_PASS（仅注册） |
| EEntity 与属性绑定 | EngenderRegistries.registerLiving | 延迟注册和 EntityAttributeCreationEvent 配对。未注册实体，调用方须为每个实体提供自己的工厂和属性 | IN_PROGRESS |
| EBlock、EItem、ETab、EEffect、ESetup、EParticle、融合系统 | EngenderRegistries | 仅建立注册表入口，包括方块、物品、数据组件、标签页、方块实体、菜单、粒子、效果、药水、配方类型和序列化器、进度触发器 | IN_PROGRESS |

## 仍须核实

* 上游在实体加入时检测游戏规则。新方案在加载世界前注册，避免在每次加入时重复修改全局表。同名非布尔规则冲突会暴露注册错误，未做模组组合测试。友军判定、掉落和尸体处理须随实体事件接入。
* 属性注册后才能构造每种生物的 AttributeSupplier。原有跟随范围、击退抗性与力量关系、属性修饰器、成长及 NBT 均留在 A3。尚未把默认数值绑定给任何生物。
* 声音条目只声明事件。播放端已编译，仍缺音频和声音定义，见[资源缺口](RESOURCE_MANIFEST.md)。不推断所有声音可播放。
* 没有触发器实例、菜单、模型、实体或粒子提供者。对话与音乐由物理客户端事件订阅，实体渲染入口待接入。附魔与战利品需按 1.21.1 的数据注册方式处理。
* [实体表](audit/entities.tsv)中 69 项均待迁移，198 个独立物品和两种方块也尚未实现。后续按 A3/A4 分批接入。

## A2 · 已编译的独立模块

本批状态为局部 COMPILE_PASS。下表仅覆盖实际编译的代码。单元测试涵盖规则和数据处理，未验证世界、图形或音频运行行为。

| 旧入口 | 新位置 | 行为与边界 |
|---|---|---|
| nexudium/EngenderTeam、Nexudium、NexudiumServer | nexudium/EngenderTeam、Nexudium、LegacyTeams、NexudiumServer | 主世界 SavedData 由所有维度共享，按队伍 ID 与队长 UUID 索引。重复登录复用队伍，支持无队长、同一队长多个历史队伍、删除与清空。保留 hasHealthBoostI，旧源码从未启用的队长属性增益不激活 |
| network/NetworkReciever、NexudiumClient、玩家登录与服务器启动回调 | nexudium/NexudiumSync、NexudiumClient、client/ClientConnectionEvents | 服务启动加载，登录创建并定向同步。每页最多 1024 队，最后一页到达才替换旧快照，断开时清空。单人集成服务器和客户端不共享可变目录。未开设服务端入站命令 |
| util/DialogColors、对话与翻译外部调用 | dialogue/Dialogue、DialogueQueue、Translations、client/DialogueOverlay | 热键栏下层显示，300 × 42 区域内最多四行，暂停时冻结。强制消息清队并重置计时。改为按 Unicode 码点显示，避免截断代理对。死亡提示和阶段台词调用方待实体迁移 |
| EngenderEventHandler:471、五种 Boss 的 IMusicInteractable | music/BossTheme、BossMusicSource、client/BossMusic | 已接入客户端原版末影龙事件。龙与凋灵优先级 3，Ghasther 为 4，命令方块凋灵与凋灵风暴为 6，Darkness 为 7。风暴在 50000、250000 切换曲目，Darkness 在 phase 大于零时切换。无声音定义时跳过切换。五种自定义实体仍待实现接口 |
| entity/other/BeamHitbox、IBeamHitboxHandler、EntityDarkProjectile:142 | entity/BeamHitbox、BeamHitbox.Handler、DarkProjectileMotion | 方块检测为端点间射线。实体保持原无限直线距离，遍历服务端已加载实体后回调。零长时不触发碰撞。追踪目标重合时仅保留阻尼，避免除零。投射物其他逻辑与渲染仍待接入 |

### 旧队伍数据的读取边界

首次创建数据时，只读尝试世界目录中的 `engender/nexudium.dat`，失败时尝试 `.dat.bak`。兼容旧版 leaderMost 与 leaderLeast。新数据写入 `data/ageofminecraft_nexudium.dat`。旧文件保持原状，单文件解码预算为 64 MiB。旧文件和备份均损坏，或已有现代文件无法读取时会明确报错，避免静默创建空队伍数据覆盖原记录。只测过临时目录中的样本，未证明完整的 1.12.2 世界可升级。
