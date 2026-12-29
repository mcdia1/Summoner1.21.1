# 源码迁移进度

**当前工作区版本为 0.8.5-indev.9。** 重新核查龙之进化 1.21 分支。友军混沌守卫使用独立模型、DE 守卫贴图与分阶段翼姿，保留原生飞行和八部位碰撞。移除强化凋灵，保留四段轰炸。混沌水晶破碎 60 秒后自动重生并恢复大招，50 格内累计 120 秒补满生命和护盾。已接入上传的水晶和火球动画。JDK 21 干净构建、两套依赖环境各 55 项测试及离线模型校验通过。未启动游戏。详见[上游对照、存档迁移与手测清单](GUARDIAN_REWORK.md)。

**0.8.5-indev.8 历史记录。** 友军混沌守卫接入龙之进化原 Boss 的飞行、动画、八部位碰撞、渲染、护盾血条、掩护射击和末段弹幕。保留友军索敌与主人 UUID，蓄力时保护主人和守卫，新增只影响敌人的引力井、穿透激光、强化凋灵与四段轰炸。护盾水晶破碎状态持久化，成功召回后修复。JDK 21 干净构建通过，两组离线测试各 49 项通过，已打包。未启动游戏。详见[新版行为与手测说明](GUARDIAN_BOSS.md)。

**0.8.5-indev.7 历史记录。** 按 GuardianFollowPlayer.md 更新友军混沌守卫。每 20 刻刷新玩家中心，24 点盘旋，近距掩护射击和 DE 普通池五种攻击，蓄力前接近中心上方 48 格。主人与攻击目标分离，保留驻守、召回及水晶恢复。启用遵守生物破坏规则与方块保护的冲撞，调整俯冲骨架和护盾遮罩。两套依赖环境各 43 项离线测试通过，已打包。未启动游戏，详见[飞行、选招与手测说明](GUARDIAN_FLIGHT.md)。

**0.8.5-indev.6 历史记录。** 末影龙更新飞行、音效、冲撞与部位判定。末影龙和友军混沌守卫在同维度主人 20 格内使用投影水晶恢复。按[混沌守卫专项](CHAOS_GUARDIAN_INTEGRATION.md)增加军团破盾支援、独立六阶友军、两步融合、指挥、护盾和技能，保留上传的四张物品贴图。已完成 JDK 21 编译、打包和两套依赖类路径各 34 项离线测试。未启动游戏，CG-01 至 CG-06 的实机验收待完成。详见[版本说明与手测清单](CHAOS_GUARDIAN_BUILD.md)。

**0.8.5-indev.5 历史记录。** 修正普通凋灵、末影龙、鸡和蜘蛛的骑乘交互、操控和座位。按[龙之进化方案](DRACONIC_EVOLUTION_COMPATIBILITY.md)接入 01–05 项，含可选依赖、战斗保护、两条条件配方、融合机 FE/OP 辅助和僵尸、骷髅装备试点。JDK 21 离线编译与打包通过，两组测试类路径各 27 项通过。未启动游戏。见[本版交付说明与手测项目](RIDING_AND_DRACONIC.md)。

**0.8.5-indev.4 历史记录。** 修正普通凋灵 F3+B 子碰撞箱的历史坐标与姿态，恢复进化期胸前命令方块，将黑色躯干和触手固定在同一骨架上。JDK 21 离线编译、打包、插值和几何核对通过。未启动游戏，详见[本版修复说明](WITHER_FIXES.md)。

**0.8.5-indev.3 历史记录。** 已修正凋灵、命令方块凋灵、凋灵风暴和末影龙的模型挂点与贴图使用，成体风暴及分裂体在离地 35–65 格间随机选取目标并平滑升降。中英文各 935 键。JDK 21 离线编译、打包和静态核对通过。客户端与服务端需同步更新，未启动游戏。见[本版说明与手测项目](BOSS_FIXES.md)。

**第二次编译与打包记录为 0.8.5-indev.2。** 见[交付说明](SECOND_BUILD.md)和[声音事件表](audit/sounds_49.tsv)。修正忽视附魔的双标签列表，适配上传音频，补充实体音效、模型及存档兼容处理。主源码编译与归档核对通过，游戏内验证由用户手动完成。以下为历史记录。

**第 48 批历史记录为全量主源码编译和开发包交付。** [开发版 JAR](../dist/Engender_Mod-0.8.5-indev.jar) · [SHA-256](../dist/Engender_Mod-0.8.5-indev.jar.sha256) · [构建记录](BUILD_REPORT.md) · [兼容性报告](COMPATIBILITY_REPORT.md)。早期记录保留当时的验证范围。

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

## A1 时的待核实项

以下为当时的记录。当前工作区已接入的属性、规则和五个实体见 03–08，均未编译。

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

## 01/45 · A2 反射与饰品依赖

基于 c69950a 对照 5972042，详见[逐点记录与证据](DEPENDENCY_REPORT.md)。仅静态检查，未执行 Gradle、编译、测试、打包或启动游戏。历史 COMPILE_PASS 不涵盖本批。

| 上游入口 | 当前处理 | 边界 |
|---|---|---|
| EntityFriendlyCreature 两条攻击路径、EngenderEventHandler.onMobHitEvent、EntityDarkness 与 EntityDarkProjectile | combat/EngenderCombat.markRecentlyHit 只刷新 100 tick，isInactiveBeforeDeathFlag 保留失活且死亡标志未置位的判断。META-INF/accesstransformer.cfg 仅公开 LivingEntity 的 lastHurtByPlayerTime 和 dead | 已写入，待实体接入和验证。事件写攻击者，其他写目标。消息、主人解析、额外血量条件仍由调用方处理 |
| EntityEvoker 四处 shieldTime、EngenderEventHandler.onLivingEvent | BLOCKED，缺少护盾提供方及龙战重置等价依据 | 未修改原版护盾或龙战状态 |
| ItemManaCollector、EntityManaOrb | 已核对 TRINKET 七槽、库存及佩戴回调、吸引与碰撞结算，公共代码无饰品库硬引用 | Curios 映射 BLOCKED。物品与实体迁移计数不变 |

<a id="owner-persistence"></a>

## 02/45 · A3 归属与持久化

沿用 main c69950a 与 01/45 的工作树，对照 [EntityFriendlyCreature 5972042](https://github.com/Mrbt0907/The-Engender-Mod/blob/5972042a900176ce118993269e047df818faf03a/src/main/java/net/minecraft/AgeOfMinecraft/entity/EntityFriendlyCreature.java) 和[存储表](audit/storage.tsv)。本批只建立[地面生物抽象基类](../src/main/java/io/github/mcdia1/engender/entity/base/EntityFriendlyCreature.java)的归属部分，继承 PathfinderMob 并实现 OwnableEntity。未注册具体实体，未运行 Gradle、编译、测试、打包或游戏。

| 上游证据 | 1.21.1 处理 |
|---|---|
| 168、311、4599–4634，OWNER_UNIQUE_ID、getOwnerId、setOwnerId、getOwner、isWild | getOwnerUUID 与 getOwnerId 共用一份同步 UUID。服务端 setOwnerId 指定或转让，传 null 显式解除。isOwner / hasOwner 比较玩家 UUID，避免依赖重生前的对象引用。无 UUID 且无待解析记录才视为野生 |
| 848、2276、4069，变形、转化及幼体继承 | 后续调用方可直接传主人 UUID，无需在线玩家。生成时应在加入世界前赋值。构造时默认野生，未照搬 301–303 依赖已有归属的同队玩家遍历 |
| 2484–2497，getTeam。NexudiumServer:18–23，玩家登录 | 原版计分板队伍沿用当前维度主人，无法解析时回退父类。另用服务端 getOwnerTeam 按主人 UUID 查询 [Nexudium.getTeamByLeader](../src/main/java/io/github/mcdia1/engender/nexudium/Nexudium.java)。复用主世界目录、重复队长索引与登录分页。显式赋主调用 ensurePlayerTeam。查找和读档不建队，解除或转让不删队 |
| 2320、2646–2677，野生生物消失条件 | requiresCustomPersistence 保护有主和待解析实体免于普通距离清除。未移植 678 的和平难度移除、930 的 AI 开关、3771 的传送冷却或 Boss 区块票据 |

### 旧键与回写

[OwnerData](../src/main/java/io/github/mcdia1/engender/entity/base/OwnerData.java) 对应 379–393、452–455。以键和 NBT 类型区分格式。读写均保留父类流程，不存玩家引用、会话实体 ID 或队伍副本。

| 读入顺序 | 恢复与下次保存 |
|---|---|
| 优先 OwnerUUID，缺失才读 Owner | 接受原生 UUID 和标准带连字符的 UUID 字符串。统一用 putUUID 写 OwnerUUID，移除旧 Owner。双键缺失或优先键为空串表示野生，写时移除两键，避免旧名字复活 |
| 仅有 Owner 玩家名 | 服务端主线程用 OldUsersConverter.convertMobOwnerIfNecessary 转换。暂时无法转换时保留原值，每 20 tick 只查一次在线玩家列表，匹配后改用 UUID。已有 UUID 不经过名字转换 |
| UUID 损坏、类型异常或身份无法确认 | **BLOCKED**，不猜测主人或改用次级键。原归属字段随实体回写，保留待解析标志，不能作为野生实体重新认领。仅凭历史名字无法证明改名或同名重用前的身份 |

### 静态路径核对

- **离线、死亡与重连**。getOwner 按需调用当前 Level.getPlayerByUUID，不缓存 Player。查不到人时只返回 null，isWild、getOwnerTeam 和 addAdditionalSaveData 均不依赖该引用。重连或重生后重新查询。
- **跨维度与重载**。主人移到其他维度后本地引用可为空，所有维度仍按原 UUID 访问同一目录。生物换维度的原版 restoreFrom 存档复制及区块重载都经 addAdditionalSaveData / readAdditionalSaveData。即使队伍未导入或已删除，UUID 仍可回写，后续登录复用既有建队逻辑。
- **首次及再次追踪**。defineSynchedData 定义 OPTIONAL_UUID 和待解析布尔值，默认空和 false。赋主与读档均通过 applyOwner 更新。按 [ServerEntity](https://mappings.dev/1.21.1/net/minecraft/server/level/ServerEntity.html) 和 NeoForge 21.1.268 的 ServerEntity.java.patch，addPairing → sendPairingData 在生成包后发送非默认实体数据，野生沿用默认值。后续转让和解除由 SynchedEntityData 的变化同步。客户端无需先收到队伍分页或见到主人，旧名和原始 NBT 不下发。尚未实测追踪时序。

## 03/45 · A3 属性与成长

以 5972042 的 EngenderConfig:54–63、EntityFriendlyCreature:160–189、329–374、444–463、1768–1812、1970–1984、2002–2179、3713–3758、4816–4824 和 entity/other/AttributeModifierEX 为据。基类 friendlyAttributes 复用七项 EngenderAttributes，跟随范围 32，初始击退抗性为默认力量 9 / 100。finalizeSpawn 在原版初始化后抽取五项基础值 [4,12)，亡灵耐力 100，fittness 为 [0.9,1.1)，活力保持 9。原版属性保存基础值。FriendlyStat 按 VGR、STR、STA、INT、DEX、AGI、FIT → vigor、strength、stamina、intelligence、dexterity、agility、fittness 读写加算值，前六项有效范围 1–100，末项 0.01–Double.MAX_VALUE。

- 同一实体同一属性按固定资源 ID 先移除再加临时修正，避免沿用旧 static 修正器跨实体共享的最后一次值。VGR 另给 fittness 加 0.3 倍，与 FIT 分开。例如基础 1、VGR 2、FIT 0.1 重载后仍为 1.7。旧档若已写错实体的修正量，无法反推原值。旧版给力量附加的继承常量 FLEEING_SPEED_MODIFIER 的准确参数缺少固定原版源码证据，BLOCKED。
- FriendlyProgress 沿用默认因子 0.045，阈值 T(n) = n² × (1F / 0.045F)，内部索引取 float 平方根 sqrt(TotalEXP × 0.045) 的整数部分，用相邻 T(n) 校正浮点边界，上限 299。显示加一。总量 22 为索引 0，达到 T(1) ≈ 22.22222 进入 1，接着总量 89 进入 2，再到 201 进入 3，余量约 1。一次从 22 跳到 201 只按最终索引触发一次升级。按新索引立即计算余量，消除旧代码短暂使用旧索引的偏差。
- gainExperience 先同步总量，再对有主且索引上升者播放特效、清效果、再生 200 tick、恢复能量 100。保留索引 298 的挑战提示与 299 的封顶音效，两档奖励 10–49 经验。未凭空追加等级属性。旧 Level 优先，例如 Level=2、TotalEXP=201 读成 T(2) ≈ 88.88889，回写只留 TotalEXP。直接读 201 恢复索引 3，不重抽基础值、不再发奖。达到 T(299) 或继续累计均保持索引 299。仅静态推演，配置入口留 44。

## 04/45 · A3 战斗与死亡

依据 EntityFriendlyCreature:1281–1445、1953–1967、2519–2644、2727–2963、3015–3449、4191，EntityAIFriendlyAttackMelee:153–174，EngenderEventHandler:280–344 及 [rules.tsv](audit/rules.tsv)。主人、同 UUID、同计分板队、野生同类和被动目标按关系过滤。异主友方默认中立，主人正在交战时重判。不再将两个空主人当成同一人。友伤允许意外伤害，不令 AI 主动选中队友。保留旧 2898 附近同队友方之间非训练伤害的额外拒绝。训练经减伤后只扣 FakeHealth。真实伤害沿用原版护甲、NeoForge 事件和无敌时间。出生保护 20 tick，近战间隔为 ceil(20 − 基础灵巧 × 0.1)，敏捷暴击清无敌帧并乘十。独立保存 SAT、近战延迟及保护剩余时间。被击、出击和击杀分别计算成长经验。保留原 322 对攻击者本人的主人来源 1 点嵌套伤害，来源已变成玩家，避免递归。

### 三规则矩阵

表中假定 doMobLoot 开启、普通成年地面生物最终死亡、无其他模组取消。友伤列针对普通同队玩家伤害。物品经验为专用召唤物品路径，非刷怪蛋。原始开关只出现在物品使用代码，如 ItemChickenItem:53。FriendlyDamage.awardSummonExperience 提供实际判定与生成，调用方随 19 迁移。

| friendlyFire | disableExpItemDrops | disableCorpses | 玩家友伤 | 召唤物品经验 | 死亡经验 / 移除（落地 tick） |
|---|---|---|---|---|---|
| 关 | 关 | 关 | 拒绝 | 有 | 2 / 600 |
| 关 | 关 | 开 | 拒绝 | 有 | 2 / 20 |
| 关 | 开 | 关 | 拒绝 | 无 | 2 / 600 |
| 关 | 开 | 开 | 拒绝 | 无 | 2 / 20 |
| 开 | 关 | 关 | 允许 | 有 | 2 / 600 |
| 开 | 关 | 开 | 允许 | 有 | 2 / 20 |
| 开 | 开 | 关 | 允许 | 无 | 2 / 600 |
| 开 | 开 | 开 | 允许 | 无 | 2 / 20 |

致死 hurt → die。LastChance 先消耗标志、恢复 1 生命并保护 200 tick，不掉落。最终死亡只调用一次 super.die，保留 NeoForge 取消点和原版战利品、装备入口。dropExperience 只登记待发，tickDeath 先消费标志再调用一次 super.dropExperience，复用经验事件。doMobLoot 关闭不发死亡经验。死亡标志和待发状态随 NBT 保存，不按每次进区重算。空中重置尸体计时，落地第二次也不能重发已消费经验。未覆盖外部反物质伤害类型、特殊 Boss 死亡和额外装备掉落差异。尚无原始反物质伤害注册映射，BLOCKED。仅静态核对。

按 1878–1885、1937–1967，普通幼体无常规战利品和死亡经验。骑士鸡例外，基础死亡经验为 10。按 2727–2754、2933–2946、3761–3768，英雄免爆炸和所列原版火焰、凋零、魔法来源，摔伤在难度修正前封顶 4。原 3023 已在 3073–3147 临时分类修正前读出本击伤害，3414–3437 移除修正。未将鸡、猪、羊的 Armored / Massive 或牛的十个分类值直接乘入本击。其他依赖分类接口的武器与技能待各自批次核对。

## 05/45 · A4 通用 AI

[17 个旧 AI 对照](AI_MIGRATION.md)列出优先级、互斥、进入、继续、清理与专属承接批次。基类注册反击、护主、协攻、最近敌人、野生幼体跟随、低血避让及开门。各生物按自身速度和距离挂 FollowLeaderGoal、FriendlyMeleeGoal。Age 决定幼体标志，缺失时回退 IsBaby。修正旧反击空目标矛盾，避免跨队和主人离线时继续攻击。静态追踪至选择器停止、目标置空、导航释放和水路径代价复原，未运行寻路。

## 06/45 · A4 友方鸡

按 EEntity:30、EntityChicken:42–383、EntityFriendlyCreature:2906–2914、4057–4114、4137–4154、ClientProxy:84 和 RenderChicken:18–56。chickenhelpful 与 chickenhelpful_spawn_egg 分开注册。专用召唤物品 chicken 留 19。地面刷怪蛋走原版生成，默认野生，不能凭使用者推断主人。对同类亲本用蛋走 FriendlySpawnEgg，服务端先初始化基础属性、设幼体和继承 UUID，再加入世界，成功才消耗。无主人 UUID 的待解析亲本不复制。归属亦可从已有 NBT 恢复。首次追踪用同步字段与已注册属性，客户端按原版鸡模型和纹理、0.3 阴影、羽翼插值、fittness 与英雄倍率显示。战利品先复用原版鸡表，原表羽毛、鸡肉与火烧条件待 41 复核。

- 0.4 × 0.7，眼高 0.665，生命 4、速度 0.25、攻击 1、基础经验 1。优先级 0 游泳、1 跟随 1.4 / 24 / 8、5 游荡 1 / 80、7 随机观察，无普通近战。成年非骑士每 600–1199 tick 产蛋，主人击打提前 40 tick。英雄每个有效目标 tick 发原版鸡蛋，速度 1.6、散布 4，不额外赋弹伤。下降速度乘 0.6，免摔。骑乘蓄力跳跃 0.6 × 力度 × fittness，高乘客有 1% 窒息机会。骑士经验 10。重载 EggLayTime、IsChickenJockey 和基类状态，死亡复用 04。
- 甲持有该鸡。乙加入甲的计分板队后，AI 清除乙目标，成年鸡可空手骑乘。乙退队后不再获骑乘权限，能否受手动伤害按 04。乙为旁观者或无敌玩家时排除出目标。甲退出或跨维，停止跟随、清目标，UUID 和产蛋存档保留。甲返回重新查询。重新赋主给乙会停止旧目标并切换 Nexudium 查询键。
- 幼年友方僵尸交互按 zombiehelpful 筛选，配对 BLOCKED 至 10 注册目标。反色、幻象、箭、头部、书层留 36–41。未宣称资源齐全或游戏验证通过。

## 07/45 · A4 共享注册与渲染

[批次分配表](audit/entity_batches.tsv)逐行对应原 [entities.tsv](audit/entities.tsv) 与 EEntity:29–97。69 个不同 ID 各有一个 primaryBatch，55 个具刷怪蛋，另有 3 个风暴部件及 11 个辅助或弹体。directCustomAI 记录直接实例化的 17 类自定义 AI 的交集，继承、专属任务及关联行另见 links 与 [AI 表](AI_MIGRATION.md)。注册职责按行为分配，文件目录与实际 Tier 可能不同。例如羊驼在 tier2 返回 TIER1，归远程 11。兔子 99 型升 TIER4，仍由 09 统一处理。阶段、吸收和战斗批次复用主体。未改历史审计状态。

FriendlyEntities.animal 复用 registerLiving，统一工厂、延迟属性绑定、配色、蛋与创造栏。EEntity.createEntity 末两参 1、true 保留。原距离 64、256、512、2048 方块分别为 4、16、32、128 区块。NeoForge EntityType.Builder.setShouldReceiveVelocityUpdates(true) 明确发送速度，实际追踪范围还受服务器设置影响。FriendlyRenderer 从原版已登记模型层烘焙，按实体注册类型化模型工厂。仅 Dist.CLIENT 的模组总线订阅者触及渲染类，公共包未导入 net.minecraft.client。静态核对未发现重复主责 ID，未做专服加载验证。

<a id="tier-one-land"></a>

## 08/45 · Tier 1 陆地动物

固定 [5972042 的 tier1](https://github.com/Mrbt0907/The-Engender-Mod/tree/5972042a900176ce118993269e047df818faf03a/src/main/java/net/minecraft/AgeOfMinecraft/entity/tier1)。按 [07 分配表](audit/entity_batches.tsv)只取 EEntity 行 31、32、34、36。下表省略命名空间 ageofminecraft。属性顺序为生命 / 移速 / 攻击 / 基础死亡经验。跟随三数为速度 / 启动距离 / 停止距离，游荡间隔均为 80。鸡仅作 06 对照。

| ID 与上游行 | 属性、体型与眼高 | AI 优先级及移动 | 专属动作与交互 |
|---|---|---|---|
| chickenhelpful · EntityChicken:42–383 | 4 / 0.25 / 1 / 1，0.4 × 0.7，0.665 | 0 游泳、1 跟随 1.4/24/8、5 游荡 1、7 闲看，无近战 | 产蛋、英雄投蛋、骑士、滑翔免摔，跳 0.6 × 力度 × fittness |
| cowhelpful · EntityCow:36–51、151–376 | 10 / 0.5 / 1 / 2，0.9 × 1.4，1.4 | 0 游泳、1 跟随 1/15/4、2 近战 1、5 游荡 0.5、7 闲看 | 主人拿桶取奶。骑乘俯头，跳 0.8 × 力度 × fittness。前进扫描外扩 2/1/2 的范围冲撞，士气大于 100 追加 2/2/2。仅普通牛名为 Bessy 时伤害乘 0.01 |
| mushroomcowhelpful · EntityMooshroom:24–112 | 10 / 0.5 / 1 / 3，0.9 × 1.4，1.4 | 继承牛全部 Goal 和冲撞，偏好菌丝 | 主人拿碗取蘑菇煲，桶回退到牛。手持剪刀掉五个红蘑菇，耗耐久 16，保留哞菇。旧 isShearable 返回 false，未重复挂通用剪切。受击使用木质音效 |
| pighelpful · EntityPig:47–248、284–352 | 10 / 0.25 / 1 / 1，0.9 × 0.9，0.765 | 0 游泳、1 跟随 1.2/16/4、2 近战 1.2、5 游荡 0.8、7 看 6 格内玩家、8 闲看 | 无鞍可骑，主人装鞍后骑速 ×1.5，跳 0.7 × 力度 × fittness。英雄目标距离平方小于 128，在外扩 32 的范围给敌人反胃、挖掘疲劳、缓慢各 200 tick，SAT 400 |
| sheephelpful · EntitySheep:56–177、182–268、373–502 | 8 / 0.23 / 1 / 1，0.9 × 1.3，1.235 | 0 游泳、1 跟随 1.2/16/4、2 近战 1.2、4 吃草、5 游荡 1、8 闲看 | 跳 0.7 × 力度。主人染色，NeoForge IShearable 一次返回 1–3 同色羊毛。吃草长毛、回复 2、掉 2–4 种子。jeb_ 有目标累加至 60，造成爆炸来源 12 点伤害，计数回到 −200 |

| ID | 专属存档与追踪 | 刷怪蛋 ID | 基础渲染依赖 |
|---|---|---|---|
| chickenhelpful | EggLayTime 服务端倒计时，IsChickenJockey 存档并同步，客户端插值拍翼 | chickenhelpful_spawn_egg | CHICKEN，chicken，阴影 0.3 |
| cowhelpful | 沿用基类，骑乘靠原版乘客同步。士气为临时计时，速度、伤害修正由属性系统处理 | cowhelpful_spawn_egg | COW，cow/cow，0.7 |
| mushroomcowhelpful | 沿用牛，无额外剪切标志或物种转换 | mushroomcowhelpful_spawn_egg | MOOSHROOM，cow/red_mooshroom，0.9。RedMushroomLayer 按 LayerMooshroomMushroom 绘制成年可见个体背部两朵和头部一朵 |
| pighelpful | Saddle 存档及布尔同步，SAT 用基类。装备掉落先清 Saddle，再掉一次鞍 | pighelpful_spawn_egg | PIG、PIG_SADDLE，pig/pig 与 pig/pig_saddle，0.75 |
| sheephelpful | Color 低四位、Sheared 第五位打包同步，存档分键。事件 10 触发吃草动画，光束目标 ID 只用于当次粒子，旧 shootTimer 未持久化 | sheephelpful_spawn_egg | SHEEP、SHEEP_FUR，sheep/sheep 与 sheep/sheep_fur，0.8。FriendlySheepModel 复用四足模型，羊毛层同步低头、剪毛、染色与 jeb_ 渐变 |

### 静态复核与续做点

- EntityFriendlyCreature:161–172、1120–1172、1937–1950、3666–3698、4057–4154。五种均走 FriendlyMount。成年友方空手骑乘，幼体由主人携带。友军可交付整叠食物至空主手，能量低于 90 或半血及以下时进食，完成后按营养值回血、按五倍营养值补能。容器、鞍、染色按专属分支先处理。生存模式不重复消耗鞍或同色染料，创造模式按现代物品接口处理。四种新动物共用群体近战注册，鸡保留独立任务。羊不继承牛的冲撞，哞菇不继承 Bessy 特例。
- 幼体尺寸减半，基础移速加 50%。主人击打增加 40 tick 士气，上限 600，临时移速和攻击各加 50% 基础值。独立修正 ID 在成年或到期时移除。客户端和服务端随 fittness 变化刷新尺寸。初生羊先判粉色 1/500，再判棕色 roll < 18，其余白色。旧灰黑分支被前一判断遮蔽。
- 共同 NBT 写 EngenderDataVersion=1，旧记录无版本，OwnerUUID、Age / IsBaby、TotalEXP / Level、Energy、七个短键、Hero、LastChance、FakeHealth、SAT 见 02–05。缺省为无主成体、经验和修正 0、能量 100、标志关闭。仅新版已记录的 EngenderPendingXp 可在重载后继续发放。无版本死亡记录无法判定是否已结算，按已结算处理，避免重放掉落。读取不调用 finalizeSpawn。基础外观、鞍、毛色和幼体依靠当前实体数据，首次追踪不依赖过往事件。
- 五个蛋均从注册范围内的配色生成，原版物品模型与中英文名已写入。动物战利品暂复用原版表，羊按剪毛和颜色选表，旧表差异留 41。木质受击、猪技能及成年声音依赖既有事件，实际声音仍为 WAITING_RESOURCE。专属外观与额外层留 36–41。
- **BLOCKED** 雷击目标 pigzombiehelpful 尚未注册。EntityPig.thunderHit 只在目标能创建且成功入世后移除旧猪，传递主人 UUID、位置、朝向、NoAI、自定义名、金剑和骑手。目标缺失或身份待解析时保留原猪。待 15 复核。06 的骑士交互同样等待 10 的 zombiehelpful。
- 03–08 沿用 main c69950a 和已有 01–02 变更。静态对照 1.21.1 映射、NeoForge 21.1.268 源码与补丁、注册项及文件差异。未运行 Gradle、编译、测试、打包或游戏，未提交或推送。仅记录下一入口 09，按要求暂停。

## 09/45 · Tier 1–2 其余基础生物

09–16 以 5972042 的 EEntity、各行对应的 entity/tier*/Entity*.java、entity/ai 和 ClientProxy 为准。表内 ID 与蛋省略 ageofminecraft 命名空间，原路径、配色与追踪参数见 [07 分配表](audit/entity_batches.tsv)。复用 02–08 的 UUID、成长、Age、Hero、SAT、目标过滤与首次追踪。表中未注明的计时均为服务端临时量，重载中断施法，已进入 SAT 的冷却随基类存档。variant、action、focusId 为当前变体、姿态和会话目标，按需同步，不保存运行时实体 ID。基础显示使用原版模型层和纹理，专属模型、反色及额外层留 36–41。FriendlySpecies.vanillaFamily 用对应原版家族的基础掉落表和已注册生物音效，原模组掉落、装备层、完整动画和专属音效尚未逐项等价。抗性列为击退抗性，普通值沿用基类初始力量 9 / 100，明确覆盖为 1 的单独记录。默认索敌范围 32，羊驼 40、恼鬼 16、烈焰人和重型傀儡及巨人 48、两种末影瞬移生物和唤魔者 64、恶魂 100。远古守卫者另有护甲韧性 10。所有结论仅作源码静态追踪。

EntityRabbit:112–176、254–398、444–515，EntityVillager:96–145、214–339、468–549、695–818。成熟胡萝卜只降一龄，农田在抵达时复查，村民消耗一粒种子或收割一次。重复读取清空八格库存再恢复。交易时锁定一个同队顾客，离开四格、换队、受伤或关窗释放。原职业分支中存在无上限 nextInt，按起始 0–4 处理。保留价格区间与双输入，现代接口补货改用 resetUses，旧版为最大次数加 2048。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| rabbithelpful · 35 | 10 / 0.3 / 1 / 0 / .09 / 1 | 跟随 1.25/32/8、跳跃、偷吃，初生 0–5，1/2500 为 99 型，攻 8、防 20、速 0.5、经验 50，额外每 10 tick 攻击并免魔法 | RabbitType 同步，MoreCarrotTicks 存档，Goal 只挂一次 | rabbithelpful_spawn_egg · RABBIT / rabbit/brown,rabbit/white,rabbit/black,rabbit/white_splotched,rabbit/gold,rabbit/salt,rabbit/caerbannog | 已接入，Toast 单独选肤 |
| villagerhelpful · 40 | 20 / 0.25 / 1 / 0 / .09 / 5 | 交易 1、近战 2、跟随 3、农田 6，离开交易 40 tick 后补货并再生 | Profession 同步，Career、CareerLevel、Riches、Willing、Offers、Inventory、Restock、TradeXp 存档 | villagerhelpful_spawn_egg · VILLAGER / villager/villager | 部分。旧 Offers 无法解码时原样保留并停交易，旧库存含 Count 或无法解码时保留并停拾取，格式转换 BLOCKED。职业层待资源 |

## 10/45 · Tier 2–3 近战

对照 EntityAICustomLeapAttack:24–68、EntityFriendlyCreature:3023–3437。普通近战以双方宽度平方和加 4 判距，间隔 ceil(20 − 基础灵巧 × 0.1)，普通击退 0.3，潜行 2.3。反击、护主、协攻 T0 优先于 T2。目标死亡、换队或超距即放弃并停路，起跳、落点范围伤害分别重新筛敌。跳扑按旧实际 1/2 概率执行。06 鸡和幼年僵尸双向交互均检查骑手、空座和关系。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| silverfishhelpful · 42 | 8 / .25 / 1 / 0 / .09 / 1 | 跟随 2、近战 3，伤后 20 tick 搜索虫蚀块，英雄召二同种，SAT 400–380 定身 | SAT 同步，警报临时 | silverfishhelpful_spawn_egg · SILVERFISH / silverfish | 接入 |
| endermitehelpful · 43 | 8 / .25 / 2 / 0 / .09 / 1 | 跟随 1、近战 2，英雄召二同种，SAT 400–380 定身 | SAT 同步，传送粒子本地 | endermitehelpful_spawn_egg · ENDERMITE / endermite | 接入 |
| wolfhelpful · 44 | 20 / .3 / 4 / 0 / .09 / 3 | 跟随 2，距离平方 4–24 扑击 3，近战 4，肉疗、骑乘、甩水 | Angry 同步，甩水 action | wolfhelpful_spawn_egg · WOLF / wolf/wolf,wolf/wolf_angry | 接入 |
| spiderhelpful · 45 | 16 / .3 / 2 / 0 / .09 / 3 | 跟随 1，4–16 扑击 2，近战 3，爬墙、免毒、骑乘，英雄 64–1024 远跳 SAT 100 | EasterEgg 存档，SAT 同步 | spiderhelpful_spawn_egg · SPIDER / spider/spider | 部分，特殊皮肤与生成骑士待核 |
| zombiehelpful · 46 | 20 / .23 / 3 / 2 / .09 / 5 | 跟随 1、近战 2，英雄距离平方 <128，SAT 700–601 震伤，640 援军，600 鼓舞 | ZombieType 同步，IsVillager、VillagerProfession、ConversionTime、Helmets、增援概率存档 | zombiehelpful_spawn_egg · ZOMBIE / zombie/zombie,zombie/husk,zombie/zombie | 部分，生命每降至 75% / 50% / 25% 以下加攻 1，虚弱村民吃金苹果后转化 200，骑士与防晒已接，装备扩展和变种外观待核 |
| polarbearhelpful · 49 | 30 / .25 / 6 / 0 / .09 / 5 | 近战 1、跟随 2，宽平方和加 9，20 tick，主目标外扩 2 扫击，不重复打主目标 | 警戒 action 0–6 同步 | polarbearhelpful_spawn_egg · POLAR_BEAR / bear/polarbear | 接入，原双重攻击合并 |

## 11/45 · Tier 2–3 远程

EntityAIAttackRangedAlly:98–146、EntityAIAttackRangedBowAlly:106–148。普通间隔取 floor(最小值 + 距离/半径 × 差值 − 基础灵巧 × 0.2)，至少 1 tick。失去视线不射击，连续可见 20 tick 后在射程内停路。换目标清理拉弓和倒计时。实体在服务端发射，Projectile.owner 为射手，归属经射手 UUID 和 FriendlyDamage 判定。使用原版实体承载弹道，专属命中规则 BLOCKED 至 24，未提前注册弹体。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| llamahelpful · 39 | 15 / .25 / 1 / 0 / .09 / 3 | 生命 15+随机 0–7+0–8，20–50/12，近身改近战，吐沫速度 2 散布 4，小麦回血 | Variant 0–3 存档同步 | llamahelpful_spawn_egg · LLAMA / llama/creamy,llama/white,llama/brown,llama/gray | 部分，24 跟踪 EntityLlamaSpitOther，无独立旧注册 |
| snowmanhelpful · 41 | 4 / .2 / 1 / 0 / .09 / 1 | 30/16，雪球 1.6，剪前后散布 1/45，烈焰人伤害 3，铺雪与融化 | Pumpkin 记录剪切位并同步 | snowmanhelpful_spawn_egg · SNOW_GOLEM / snow_golem | 部分，24 行 92 snowballharmful，南瓜层待补 |
| skeletonhelpful · 47 | 20 / .25 / 6 / 0 / .09 / 4 | 弓蓄力 20、冷却 5、半径 15，近身敲击，箭速 1.4，英雄 SAT 500 中 489–471 连射或近战五倍伤害 | SkeletonType 同步，Helmets、装备存档 | skeletonhelpful_spawn_egg · SKELETON / skeleton/skeleton,skeleton/wither_skeleton,skeleton/stray | 部分，24 行 94 tippedarrowother，弓与衣甲层待补 |

## 12/45 · Tier 1–3 收尾

依据 EntityOcelot:50–64、EntityAICreeperSwell、EntityCreeper:186–237、328–427、EntitySlime:111–148、217–304、436–464、550–561。引信在失去目标或视线后退火，手动点燃独立。英雄爆破清空点燃位以免下次误自毁。分裂在 super.die 确认死亡后执行一次，LastChance 或死亡事件取消不会分裂，读档按 Size+1 恢复且不补满生命。下表史莱姆属性按最小体型，实际生命 s²、速 0.35+0.15s、经验 s。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| ozelothelpful · 37 | 10 / .3 / 3 / 0 / .09 / 1 | 跟随、跃击、近战，每 40 tick 驱赶 6 格内原版苦力怕，不重复挂 Goal | 无额外键，位置同步 | ozelothelpful_spawn_egg · OCELOT / cat/ocelot | 接入 |
| creeperhelpful · 48 | 20 / .25 / 2 / 0 / .09 / 5 | 避猫，半血内 3 格起爆 7 格退火，打火石、雷击、药云，英雄 20 强度 SAT 800 | powered、Fuse、ExplosionRadius、ignited、FuseProgress，蓄力 action 同步 | creeperhelpful_spawn_egg · CREEPER / creeper/creeper | 接入，闪电层待补 |
| slimehelpful · 50 | 1 / .5 / 1 / 0 / .09 / 1 | 跳跃追击、喂球增大、分裂 2–4 个半尺寸同种，英雄落地震击 SAT 100 × 尺寸 | Size、wasOnGround、Split，尺寸同步 | slimehelpful_spawn_egg · SLIME / slime/slime | 接入，外层待补 |
| lavaslimehelpful · 51 | 1 / .5 / 3 / 2 / .09 / 1 | 攻 s+2，防 2s，跳跃间隔四倍，免火，岩浆膏喂养 | 继承 Size 和分裂标志 | lavaslimehelpful_spawn_egg · MAGMA_CUBE / slime/magmacube | 接入 |
| prisonslimehelpful · 52 | 1 / .5 / 2 / 1 / .09 / 1 | 攻 s+1，防 s，免火，定身减速，困难 1/3 清目标 | 继承 Size 和分裂标志 | prisonslimehelpful_spawn_egg · SLIME / slime/slime | 部分，专属材质 WAITING_RESOURCE |

### 第 12 批对前三阶的核销

按 EEntity 29–53 的源码目录分组，完整 ID 见分配表。以下“接入”指基础行为已写入，不含资源和运行验收。部分和阻塞均有对应行。

| 范围 | 接入 | 部分或 BLOCKED | 分配给后续批次 |
|---|---|---|---|
| tier1 | chickenhelpful、cowhelpful、mushroomcowhelpful、rabbithelpful、sheephelpful、ozelothelpful | pighelpful 雷击已于 15 接入，chickenhelpful 骑士已于 10 接入 | bathelpful、parrothelpful → 14 |
| tier2 | silverfishhelpful、endermitehelpful、wolfhelpful | villagerhelpful 旧交易，雷击转化已于 15 接入，llamahelpful、snowmanhelpful 专属弹体 → 24 | squidhelpful → 13 |
| tier3 | polarbearhelpful、creeperhelpful、slimehelpful、lavaslimehelpful | spiderhelpful 骑士，zombiehelpful 装备，skeletonhelpful 箭，prisonslimehelpful 材质 | vexhelpful → 14 |

以上为 12 批的阶段清单。后续 13、14、15 已分别接通水生、飞行和两条雷击转换。按源码目录列出可避免实体动态 getTier 漏项，如 EntityVex 在 tier3 返回 TIER1。每行只由 07 表中的主责批次注册。

## 13/45 · 水生与两栖

EntitySquid:319–344、387–435，EntityGuardian:419–490、554–706 及 EntityElderGuardian.updateAITasks。入水停止陆地导航，切换 WaterBoundPathNavigation 和三维转向，水中阻尼 0.9，闲置下沉 0.005。离水停水路，恢复地面控制和重力。主人隔岸时不套用陆地传送，守卫者按跟随周期重试，鱿鱼在水里沿水平方向靠近。水中死亡计时可推进。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| squidhelpful · 38 | 10 / .7 / 1 / 0 / .09 / 2 | 近战 2，水中漂游、追击，距主人平方 >128 靠近，骑手夜视和水肺。离水从 300 扣至 −10，受 3 伤并重置为 0 | 原版 Air 存档同步，漂游向量临时 | squidhelpful_spawn_egg · SQUID / squid/squid | 接入 |
| guardianhelpful · 59 | 30 / .4 / 6 / 0 / .09 / 10 | 48/8 跟随，陆地扑跳，静止反刺 2。光束 −10 预热、80 释放，士气加速，失去视线停束，英雄 SAT 600 | focusId、action、SAT 同步，读档重新蓄力 | guardianhelpful_spawn_egg · GUARDIAN / guardian | 接入，光束暂用粒子 |
| elderguardianhelpful · 68 | 80 / .3 / 8 / 20 / 1 / 50 | 60 释放并击飞，游荡 400。半径 50 每 20 tick 急迫/疲劳，每 200 tick 概率速度/缓慢，附反胃 | 同守卫者，玩家效果由原版同步 | elderguardianhelpful_spawn_egg · ELDER_GUARDIAN / guardian_elder | 接入 |

## 14/45 · 普通飞行生物

EntityBat:215–325、EntityParrot:109–192、EntityVex:133–162、326–388、EntityBlaze:186–224、595–646、EntityGhast:162–210、458–526。FlyingPathNavigation 配合 FlyingMoveControl 限制转角 20，空闲选已加载无碰撞位置，追击或跟随抢占 MOVE，路径失败重选，不执行地面传送。失去目标停止追击和蓄力，空中减速悬停，死亡恢复重力。恼鬼仅冲锋时穿障。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| bathelpful · 29 | 6 / .7 / 1 / 0 / .09 / 1 | 跟随 2/16/8、近战、天花板倒挂，主人空手获 200 夜视，蝙蝠幸运 100 | BatFlags 同步 | bathelpful_spawn_egg · BAT / bat | 接入 |
| parrothelpful · 33 | 6 / .25 / 2 / 0 / .09 / 0 | 跟随 1.33/15/4、近战、五色，1/50 采样 20 格内仿声 | Variant 同步 | parrothelpful_spawn_egg · PARROT / parrot/parrot_red_blue,parrot/parrot_blue,parrot/parrot_green,parrot/parrot_yellow_blue,parrot/parrot_grey | 部分，原版存在的仿声事件可用，原模组专有映射待补 |
| vexhelpful · 53 | 14 / .7 / 2 / 0 / .09 / 3 | 铁剑，1/7 冲锋，英雄 SAT 900–601 连续索敌 | BoundX/Y/Z、LifeTicks 存档，冲锋 variant 同步 | vexhelpful_spawn_egg · VEX / illager/vex,illager/vex_charging | 接入 |
| blazehelpful · 54 | 20 / .25 / 6 / 0 / .09 / 10 | 3 格内近战，蓄 60、间隔 6 三发、休息 100，士气减半。湿伤 4，英雄 SAT 800–791 16 格灼烧 | action 火球蓄力及 SAT 同步 | blazehelpful_spawn_egg · BLAZE / blaze | 部分，24 专属小火球，原版代发 |
| ghasthelpful · 58 | 10 / .25 / 17 / 0 / .09 / 20 | 瞄准前推 10 tick，蓄 20 后大火球，幼体小火球，间隔 40/30。英雄 SAT 1200–1101 声波 | ExplosionPower、Eleanor 存档，攻击皮肤同步 | ghasthelpful_spawn_egg · GHAST / ghast/ghast,ghast/ghast_shooting | 部分，24 专属大火球、Eleanor 特殊表现待补 |

## 15/45 · Tier 4 特殊能力

对照 5972042 的 entity/tier4 同名类。下表距离条件用距离平方，计时单位为 tick。SAT 在基类服务端递减并回写，action、focusId、variant 通过 SynchedEntityData 提供首次及增量状态。敌对目标经 enemy / validTarget 复核，排除死亡、旁观、异维度与失联主人。女巫锁定目标 ID，换目标、失联、重载或英雄状态解除均取消未释放效果并保留冷却。已点燃的引信可独立燃尽，爆炸蜘蛛的英雄放大要求有效目标，普通苦力怕依旧按英雄状态判断。普通减速按旧基类 inflictCustomStatusEffect 的难度倍率计算。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| cavespiderhelpful · 55 | 12 / .3 / 2 / 0 / .09 / 2 | 继承攀爬、骑乘与英雄扑击 100，命中中毒 II 140/300/420（52–69） | 继承蜘蛛 EasterEgg、SAT、速度 | cavespiderhelpful_spawn_egg · CAVE_SPIDER / spider/cave_spider | 已接入 |
| creederhelpful · 56 | 20 / .33 / 4 / 0 / .09 / 10 | 蛛行，禁用普通扑击，<128 点燃，默认 30 后爆炸，英雄 20×蓄能倍率，800 冷却，带电命中引雷（263–287、379–449） | powered、Fuse、ExplosionRadius、ignited、FuseProgress，膨胀 | creederhelpful_spawn_egg · SPIDER / spider/spider | 部分，缺混合模型和斩首掉落 |
| endermanhelpful · 57 | 40 / .25 / 7 / 20 / .09 / 10 | 跟随 48/12，凝视缓慢 X、失明 60，<512 群袭半径 128，1200 或 Andrea 20，闪避耗能 3，瞬移 1% 同主末影螨（253–356、435–451、740–791） | Andrea、OmniDodge、carried、carriedData、CarriedState，搬运和张口追踪 | endermanhelpful_spawn_egg · ENDERMAN / enderman/enderman | 部分，BLOCKED 旧数字方块及非零元数据原样保留，取回已识别方块和骑乘已接，调试命名、风暴交互未接 |
| icespiderhelpful · 60 | 18 / .3 / 2 / 0 / .09 / 3 | 扑击 100，命中缓慢 II 160/320/480，普通以上虚弱，困难失明 40 及 1/3 清目标（40–63） | 继承蜘蛛，药效同步 | icespiderhelpful_spawn_egg · SPIDER / spider/cave_spider | 部分，缺专属皮肤 |
| icyendercreeperhelpful · 61 | 30 / .2 / 4 / 10 / .09 / 10 | 跟随 48/12，高度 ≤2.5 凝视 60，<512 群袭 128、1200，遇水 2 伤害、闪避（200–245、325–327、579–594） | SAT、凝视、瞬移 | icyendercreeperhelpful_spawn_egg · ENDERMAN / enderman/enderman | 部分，缺冰霜模型，骑乘和末影之眼已接 |
| pigzombiehelpful · 62 | 20 / .25 / 5 / 2 / .09 / 5 | 继承近战，受击愤怒 600 加速 .075，士气 >200 追击，<目标宽+9 击飞 2、五倍伤害，500（106–192） | Anger、OldPEPigman，挥臂与冲刺 | pigzombiehelpful_spawn_egg · ZOMBIFIED_PIGLIN / piglin/zombified_piglin | 部分，旧皮肤留键，持鞍骑乘与雷击转换已接 |
| prisonspiderhelpful · 63 | 20 / .3 / 2 / 0 / .09 / 3 | 扑击 100，命中清速度，缓慢 100/200/500，困难 1/3 清目标（37–53） | 继承蜘蛛，药效同步 | prisonspiderhelpful_spawn_egg · SPIDER / spider/spider | 部分，缺专属皮肤 |
| shulkerhelpful · 64 | 30 / 0 / 4 / 0 / .09 / 10 | 贴面闭壳护甲 +20、挡箭，<2000 首发 60 后每 20–110 或士气 5，<16 近战，<512 半径 48 齐射冷却 800（600–619、713–734、981–1022） | AttachFace、Peek、Color、APX/Y/Z，面向、开盖、染色和目标同步，失效闭壳 | shulkerhelpful_spawn_egg · SHULKER / shulker/shulker | 部分，用原版追踪弹，缺旧友方弹效果，贴面旋转仅静态核对 |
| vindicatorhelpful · 65 | 24 / .35 / 5 / 15 / .09 / 10 | 跟随 32/6，铁斧近战，Johnny 命名启用破门，追敌冲刺，无独立冷却（221–286） | Johnny、装备、攻击姿态 | vindicatorhelpful_spawn_egg · VINDICATOR / illager/vindicator | 部分，原版破门，未复刻旧动画 |
| witchhelpful · 66 | 26 / .25 / 2 / 0 / .09 / 10 | 每 40（敏捷修正）投掷 1/3 瓶，饮用与施法互斥，<256 起手，1200→1180 将 24 内非 Boss 非友方 Mob 转原版猪（146–178、212–246、306–368） | SAT、装备、饮用与变形姿态，村民雷击继承主人 | witchhelpful_spawn_egg · WITCH / witch | 部分，缺友军药剂与专属投射物，原版溅射范围仍需复核 |

## 16/45 · Tier 5 精英生物

对照 entity/tier5 同名类、EntitySpellcasterIllager:214–293 和 EntityFriendlyCreature:839–888、2266–2295。属性另加护甲韧性，雪怪、铁和监狱为 15，冰、熔岩、巨人和永恒之源为 10，两名施法者为 5。距离门槛除特别注明外用平方值。落地前检查英雄、存活、主人与 SAT，先写冷却再做一次不破坏地形的冲击和敌方过滤。普通落地也可触发，雪怪没有自动英雄起跳。近战随机修正用 finally 移除。冰系按距离平方 >100、飞行或高差 >4 选远程，与近战互斥。

施法分为前摇、姿态总时长和自起手计算的独立冷却。默认前摇 20，士气加速前摇和姿态。单一 spell 占用 MOVE/LOOK，释放一次，换敌、死亡、旁观、跨维度、失去归属解析、中断或重载均不重放效果。重载保留 SpellTicks、SpellCooldowns，丢弃运行时目标。SAT 与冷却独立，英雄雷击释放时才设置 1800。召唤前校验区块和空间，经 addAlly 写入 UUID 再加入世界。旧 LifeTicks 对所有实体生效，耗尽后每 5 tick 降一点最大生命。MirrorTime、IllusionTime 为同步并持久化的公共状态，受伤解除幻形。

| ID · EEntity 行 | 生命 / 移速 / 攻击 / 护甲 / 抗性 / 经验 | AI、技能与触发条件 | 专属存档与同步 | 蛋及基础模型层 / 纹理 | 进度与缺口 |
|---|---|---|---|---|---|
| abomniablesnowmanhelpful · 67 | 200 / .25 / 10 / 25 / 1 / 50 | 跟随 48/8，近战随机 +0–250%，高于半血时每 20 发 8 伤雪球至 -80 重置 40，半血及以下 -20 至 -100 每 2 发 4 伤，-120 重置 20，落地 300（233–350、444 起） | SAT、挥臂、雪球持久数据 | abomniablesnowmanhelpful_spawn_egg · IRON_GOLEM / iron_golem/iron_golem | 部分，铁傀儡模型放大 2 倍，依赖原版雪球伤害事件 |
| eversourcehelpful · 70 | 12 / .25 / 2 / 20 / 1 / 20 | 跟随 16/8、骑乘、缓降和近身攻击，成年非骑士 200–799，英雄再产 100–199，42 项按 items.tsv 对应（95–220） | EggLayTime、IsChickenJockey、PendingOutput，骑士标志同步 | eversourcehelpful_spawn_egg · CHICKEN / chicken | BLOCKED 第 19 批等物品注册，保留待发项每 20 重查，不转刷怪蛋 |
| evokerhelpful · 71 | 24 / .25 / 8 / 20 / 1 / 50 | 跟随 32/6，转化、净化、变形、羊变色、召唤、陨石、雷击、火球和近身尖牙，详下（257–286、404–1780） | SpellTicks、SpellCooldowns、MorphTime、目标和施法姿势，变形体保存 PolymorpherData | evokerhelpful_spawn_egg · EVOKER / illager/evoker | 部分，BLOCKED 护盾提供方、后续专属投射物和 Boss |
| gianthelpful · 73 | 100 / .25 / 50 / 24 / 1 / 50 | 跟随 48/8，免火和摔伤，<128 跃起 2，落地半径 48、高差 3、伤害 50/25、冷却 500（264–336） | SAT 与挥臂，变形还原 | gianthelpful_spawn_egg · ZOMBIE / zombie/zombie | 部分，经验按构造末次写入 50，基础僵尸模型放大 6 倍 |
| icegolemhelpful · 74 | 60 / .255 / 5 / 20 / 1 / 20 | 跟随 48/8，潮湿或高温融化，近战随机 +0–75%，40 雪球 4 伤，<64 起跳，落地 300（228–378） | SAT、挥臂，雪球伤害 | icegolemhelpful_spawn_egg · IRON_GOLEM / iron_golem/iron_golem | 部分，缺冰模型及专属投射物 |
| illusionerhelpful · 75 | 32 / .5 / 8 / 20 / 1 / 50 | 跟随 32/6，持弓蓄力 20，空手近战，友方幻形 12000、伪装 12000、镜像 1200、恐惧及致盲 400（226–318、394–889） | 保留 DiguiseID、DiguiseTime 原拼法，LastBlind、装备、施法和镜像同步 | illusionerhelpful_spawn_egg · ILLUSIONER / illager/illusioner,villager/villager,illager/vindicator,illager/evoker | 部分，以原版纹理和镜像偏移表现，恐惧仅本次加载有效 |
| villagergolemhelpful · 76 | 100 / .25 / 7 / 20 / 1 / 20 | 跟随 48/8，随机 +0–250%，治愈僵尸村民，<64 跃起 1，半径 24、高差 3、伤害 24/12，冷却 300（289–382、446–473） | SAT、挥臂、变形还原 | villagergolemhelpful_spawn_egg · IRON_GOLEM / iron_golem/iron_golem | 已接入基础路径，特殊职业及渲染层待核 |
| magmagolemhelpful · 77 | 80 / .25 / 7 / 20 / 1 / 20 | 跟随 48/8，随机 +0–50%，免火，遇水 8 伤，攻击燃烧 15 秒，反伤 2 及 1/3 点燃 5–9 秒，落地 300（222–314、363–383） | SAT 和挥臂 | magmagolemhelpful_spawn_egg · IRON_GOLEM / iron_golem/iron_golem | 部分，缺专属材质，反伤排除盟友及反伤递归 |
| prisongolemhelpful · 78 | 100 / .3 / 7 / 20 / 1 / 20 | 跟随 48/8，随机 +0–150%，清速度及难度缩放缓慢，落地 300（257–330、356–376） | SAT、挥臂、AltSkin | prisongolemhelpful_spawn_egg · IRON_GOLEM / iron_golem/iron_golem | 部分，旧皮肤状态可读写，缺专属纹理 |


### 16 批施法、召唤与回退明细

表内三项依次为前摇、占用施法姿态总时间、从起手计算的冷却，单位 tick。判定基于旧逻辑等级索引。英雄雷击的 SAT 与普通法术表分别递减。若读档时 SpellTicks 仍有剩余，只等待剩余时间，不依赖原世界的实体数值 ID。

| 入口 | 时间 | 释放条件及结果 |
|---|---|---|
| Evoker 转化、强化 | 10 / 20 / 10，20 / 40 / 0 | 主人同维度且在线。32 格查野生非英雄、非 Boss、非限时个体，每次推进 2 + 等级整除 10 步。按旧 timesToConvert 先判阈值再递增，200 后每 40 衰减一步。强化清除异常，给主人加再生和饱和，可转化猪、蓄能苦力怕、强化兔与小史莱姆。|
| Evoker 变形、变色 | 20 / 60 / 2400，40 / 40 / 40 | 等级 50–99 变铁傀儡，100–199 变巨人。先保留原 NBT 并复制归属、等级、成长、英雄和复活标志，入世成功才移除原实体。正常到期或致死恢复唤魔者，重设变形等待 600 或 2000。空闲时在 16 × 4 × 16 范围按阵营红蓝互换原版羊，检查 mobGriefing。|
| Evoker 召唤 | 20 / 60 / 400 | 32 格内限时个体超过 10 时不再召唤。默认恼鬼 4–11，等级 10、20、50、100、150、200 分别解锁僵尸 4–9、骷髅 2–7、烈焰人 2–5、末影人 2–3、冰傀儡 2、熔岩傀儡 2。英雄数量翻倍。每次施法一次抽取数量，非旧循环逐次重抽。|
| 召唤物生命 | 智力 × max(10, 等级)，抗性及抗火各 4000 | 恼鬼额外保存出生锚点。使用原版生成初始化后设置 LifeTicks 和主人再入世。限时生物不掉普通战利品，寿命耗尽后每 5 tick 扣最大生命，降至 4 停止 AI，耗尽移除。离线不改主人，卸载不扣时。|
| Evoker 陨石、雷击 | 20 / 40 / 1200，20 / 40 / 240 或 1200 | 等级 50 起对 64 格内敌人发射强度 8 大火球。等级 10 起雷击距离 30.48，英雄且 SAT 为 0 时距离 64 并群击，重设 SAT 1800。当前用可视闪电与单体 thunderHit，旧射线和护盾清零未接。|
| Evoker 火弹、火球、尖牙 | 20 / 40 / 80、160、100 | 等级 1 起距离 36.576 内小火球，等级 3 起大火球强度 4。保留旧大火球无实际距离上限的分支。距离小于 4 且目标不高于自身 1 格时，按等级生成 2–8 环，每环 5 × 环序，每环延后 10。|
| Illusioner 友军幻形、伪装 | 20 / 60 / 200，20 / 40 / 100 | 无敌对目标时给同队非幻术师幻形。自身有主且空闲时按露天白昼和等级 50 分界选择村民、卫道士或唤魔者外观。伪装持续 12000，受伤或到期解除。|
| Illusioner 镜像、恐惧、致盲、友军镜像 | 20 / 20 / 340，20 / 40 / 500，20 / 20 / 180，20 / 40 / 100 | 镜像持续 1200。敌方非亡灵非 Boss 寻路生物触发恐惧，在目标周围 8 格内让敌方寻路生物随机逃跑，限 400 tick。致盲 400，按 UUID 避免连续命中同一个目标。|

### 09–16 末次静态核对及续做点

- 以 [分配表](audit/entity_batches.tsv) 的 primaryBatch 为边界，09–16 各接入 2、6、3、5、3、5、10、9 个 ID，共 43。逐行比对 source、proposedId、eggId、双色、追踪距离、模型、两种语言键及报告行。合计 48 个唯一注册、48 个刷怪蛋模型和 48 个客户端绑定。保留旧拼法 ozelothelpful、abomniablesnowmanhelpful、villagergolemhelpful 与 DiguiseID / DiguiseTime。
- 两种末影骑乘沿用 FriendlyMount，末影之眼按上游 EntityEnderman:545–588、EntityIcyEnderCreeper:422–456 调用原版末地入口。为避免中立关系错误搬走其他玩家的单位，当前只接受主人并带走 256 格内可跨维度、未载人且未骑乘的同主单位。主人换维被取消时不转移队伍。不会从末地反向送往主世界。多人并发及部分单位被其他模组拦截尚未验证。
- 转化按 getTier() 和各实体 timesToConvert() 覆盖值核对。例外包括返回 TIER1 的恼鬼、卫道士、幻术师，固定 3 的蠹虫、末影螨、雪傀儡，骷髅 13 / 27，苦力怕 13，洞穴蜘蛛 17，瞬移两种 27，史莱姆家族 4 × 尺寸。转化进度为临时量。出生、召唤和旧档路径已静态追踪，实际运行未验证。
- **BLOCKED** 09 的旧 Inventory / Offers 缺少完整格式迁移依据，保留无法解析的数据。15 的旧方块数字 ID、旧元数据及 Andrea 调试开关缺失。16 永恒之源产物等待 19 的 EItem 注册。恢复点为 EntityVillager.readAdditionalSaveData、EntityEnderman.readAdditionalSaveData、EntityEversource.aiStep。
- **BLOCKED** 11、14–16 的特制弹体和射线依赖 24、25。原版投射物仅承接已有的弹道和归属路径，未提前注册。唤魔者的毒雾、魔法飞弹、远程隐形尖牙、分解和冰霜射线仍缺专属命中逻辑，恢复点为 EntityEvoker.selectSpell / release。shieldTime 依赖仍见 [依赖报告](DEPENDENCY_REPORT.md)。200 及以上的 Boss 变形与 300 级凋灵召唤待 26、27，当前排除未注册形态和对应抽签分支。没有将其他单位冒充 Boss。
- **WAITING_RESOURCE** 现用原版基础模型和可用纹理。渲染替代见各 ID 的表格，含混合生物、盔甲、持物、变体、贴面姿态、镜像及原始声音。未做资源补齐或画面验收。
- 差异检查包含已跟踪和未跟踪文件的空白检查、注册及文档交叉核对、1.21.1 映射和 NeoForge 21.1.268 接口阅读。未运行 Gradle、编译、测试、打包或游戏。没有新构建结论。第 16 批后按要求暂停，不进入 17。

## 17/45 · 普通实体收尾

上游 5972042，EEntity:80、EntityPortal:91–186、281–342、377–969、970–1127。继承 FriendlySpecies，注册 ageofminecraft:portal 与 portal_spawn_egg，配色 0x575757 / 0x463a60，追踪 2048 格换算 128 区块，每 tick 同步。生命 1000 + 等阶 × 500，攻击 20 + 等阶 × 5，速度 0，护甲 30、韧性 20、范围 96，经验 6000 × (1 + 等阶)，初始等级按旧上限截到索引 299。九个 PartEntity 由父体分配连续编号，中心和四塔转发伤害，四边免伤，伤害上限 100，免爆免火。静止反击，过 80 tick 四塔各自锁敌，间隔 60 / 30 / 高士气 1，复查阵营、距离、存活和视线。旧 MetaData 读写，目标 ID 只同步，四组剩余时间及退杖标志存档。主人空手回收，潜行复用同主末地转移。

五组抽签按 2、3、6、12 独立累加，第四组上游 nextInt(12) 的 case 12 不可达，未提高卫道士概率。凋灵分支待 26。方块模型拼合基础外观，原 RenderPortal、音画和舞蹈分支待资源。塔击暂用可视闪电和一次目标结算，旅行效果待 25，未重复触发原循环对同一对象的伤害。普通死亡沿用基类一次经验结算，未复制 60 tick 分摊。旧拆方块路径保留 mobGriefing 及可破坏性检查。完整 69 行核销见 [按 ID 的工作区状态](audit/entity_coverage.tsv)，未改写原审计表。

## 18/45 · 物品与刷怪蛋

[198 项分配](audit/item_batches.tsv)按 registry/EItem:328–532 与注册行 537 起逐一对应。18 负责星、58 本书、60 种融合材料共 119，19 负责 60 种召唤和 11 种控制，20 负责 3 个容器及 5 把刀。独立方块物品 ageofminecraft:mob_spawner_spc 和 ageofminecraft:guard_block 归 21，均不占 198。创造栏 engender 从同一有序注册集合取物品。蛋沿用原版刷怪蛋栏，[55 组实体与蛋](audit/entity_coverage.tsv)中 49 组已绑定，凋灵、龙、巨型恶魂、命令方块凋灵、凋灵风暴、黑暗分别待 26、27、29、30、31、35。颜色、区块距离与旧名见 entity_batches.tsv。

ItemLearningBook 和 EntityFriendlyCreature:776–807、1593–1735、3992–4011，主人交给空主手，原版装备负责存档及同步。空闲按智力间隔 1/80 学习，累加五属性含负值，扣一次耐久，遇敌退书。仅 6 阶填满等级。上游 EXPERIENCE 构造参数在学习路径未发放，未额外发经验。ItemFusion 与 MCSM 复用成本、堆叠 16，结算见 22。资源 WAITING_RESOURCE，使用原版物品模型和基础名称，未迁移阅读姿态和原文全部本地化。

## 19/45 · 召唤与控制

registry/EItem 的 60 个 ItemTierItem 子类按原 getTimeToSpawnMob 秒数和经验写入 EngenderItems.summons。召唤先验编辑权、区块、边界、实体类型与空间，再设置主人，整组入世成功才扣 1 和按 disableExpItemDrops 发经验。鸡骑士、蜘蛛骑士及四骑士任一加入失败，撤销前面已加入者。永恒之源 42 个输出现在可解析。变体沿用兔、僵尸及骷髅 API。龙、巨型恶魂、凋灵、凋灵风暴物品的目标分别为 27、29、26、30，BLOCKED 前均返回失败，不扣物品，最后一项按 ItemWitherStormItem 召命令方块凋灵，1 tick 无敌等待 30。

ItemCarrier、ItemEngenderStatChecker、ItemHeroMaker、ItemLastChance、ItemTrainingStick、两号角和四法杖。captured 组件持久化并同步一次完整实体快照，捕获仅限本人生存单位，排除骑乘、牵绳和限时单位。释放校验命名空间、类型、本人 UUID、已加载世界 UUID 冲突和落点，只在 addFreshEntity 成功后清除。检查器以动作栏显示基础属性。英雄和复活道具拒绝重复，无效或越权不扣。训练半径 32，蹲下解除。号角士气 600 tick，龙号角引敌，龙降落待 27。法杖 Rank 0–4 组件，转化复用阈值，召回只查本维已加载实体，最高阶不重复扫描。传送门杖按阶初始化、成功后消耗，拆除退同阶。权限收紧，禁止改动别人归属，因此指挥杖只执行最高阶野生转化，低阶原夺主分支禁用，避开 nextInt(0)。未替换成无条件驯服。旧掉落携带器自动放出、龙偏移、专用检查界面与成就触发待相关依赖。

## 20/45 · 法力与特殊物品

ItemManaCollector:29–335 的三型容量、10 档 Rank、双通道整数、五档显示及最高阶空满创造栈见[依赖报告](DEPENDENCY_REPORT.md)。先算余量再加，负量、错通道、已满充入及空栈放出均为 0。原 increaseHolding 负数反向增加，现拆为 charge/drain，均返回实际转移量。无手动开关，按球类型切换。服务端普通背包每 tick 查询 24 格，收款复核玩家和栈引用，换至另一槽仍在库存可收，移出则拒收。ManaCollector.Orb 的实际生产者与碰撞待 25，饰品 ABI 仍 BLOCKED，不导入 Baubles/Curios。

ItemCleaver:39 起、EntityFriendlyCreature:2986 及八种 canBeButchered 覆写。五种材质按剑属性、耐久，击杀六类原版目标掉头，右键仅主人可处理列入名单的成年友军，排除杀手兔。原版动物排除驯养类、发情和无法同种繁育者。确认死亡后按材质和抢夺重复抽取同一掉落表，避免生成临时实体和重复死亡事件。特殊掉落和经验与逐只生成仍有差异。静态对表 119 + 71 + 8 = 198 个 EItem ID，注册缺额 0，功能阻塞另计。

## 21/45 · 方块与方块实体

registry/EBlock、blocks/BlockGuardBlock:31–89、BlockMonsterSpawnerSPC:35–133、TileEntityMonsterSpawnerSPC:123–148、256–279、368–383。仅两方块及两件同名 BlockItem。guard_block 激活半径 48，主人、存活、成年、非恶魂/潜影贝/传送门，GPX/GPY/GPZ 与维度保存。巡逻偏移 ±12，限制半径 16 互斥跟随，未加载跳过，已拆清除。空手潜行解绑，快照及改主清除。FriendlyInteractions 在骑乘交易前处理工具。

mob_spawner_spc 服务端三槽、比较器、命名与菜单入口，方块实体身份、同世界、距离平方 ≤64 才有效。Items 按 1.21.1 容器格式，余额上限 2000000/20000，进度与余额改为 int，旧 short 读取后限幅，既有溢出值和 1.12 物品序列化不能无损恢复。只在变更方块种类时一次性清槽掉落，卸载不掉。正式球等待 25，正常采掘用方块战利品 copy_components 仅转存余额和名字，重放时读取，未把三槽复制进物品。创造拆除等无方块战利品路径不返余额。未启用 beacon_spc。菜单及配方在 22–23 接续。

## 22/45 · 融合配方

[逐条配方与来源](audit/fusion_recipes.tsv)记录 MobSpawnerRecipes 构造行、EItem 两类材料成本及各产物 getTimeToSpawnMob 行。仅按注册物品匹配，消耗一个，秒数 ×20。沿用固定结果栈的默认组件，不将输入自定义数据传给产物，输出只与同物品同组件的未满栈合并。每刻先转入余额，源余量 >201 或 >51 时分别至多 200 或 50，否则 1，受机器余量限制。TileEntityMonsterSpawnerSPC:284–363 的旧路径先扣费再调用 canSmelt，可能在恰好足够时吞费。改为同一服务端 tick 一次验证，一次结算。条件不足进度每刻减 1 到零，切换配方重置。

| 静态场景 | 预期 |
|---|---|
| fusionbat ×1、法力 1、熵 0、空输出 | 第 100 tick 消耗 1 件和 1 法力，得到 bat ×1 |
| 同上缺材料或法力 0 | 不扣费，不产出 |
| fusionchicken 同耗时同成本 | 只能产 chicken，不继承 bat 的进度 |
| bat ×15，组件相同 | 允许增长到 16 |
| bat ×16、改名 bat 或 chicken 占位 | 不扣料或费，进度衰减 |
| fusionwitherstorm ×1、100000/5000 | 24000 tick 得 witherstorm，召唤仍待 30 |

旧经验表单列备查，原 Result.onTake 仅触发物品栏变化，没有领取配方经验的调用。

## 23/45 · 融合菜单与结算

ContainerMobSpawner:29–46、116–185、188–283。三个机器槽按原坐标，原料 0、采集器 1 单件、产物 2 只取。玩家背包 [3,30)、快捷栏 [30,39)。快速移动按类型定向，只移动能放下的部分，满包时无变化。原版槽与玩家物品栏变化负责同步，菜单不另发经验或产物。独立客户端 FusionScreen 与五字段进度，法力拆成两个 16 位字，熵和最大 24000 tick 分别单字。

两名玩家各有独立菜单，同一服务端三槽，取物按当前余量依次处理。机器单一 serverTick 结算，开关菜单不改进度、不清槽。输出塞满或冲突时不扣材料，余额仍可从采集器转入。卸载保存 RecipeInput、CookTime、CookTimeTotal、两余额和物品，重载相同配方继续，换料重置，离线不补算。破坏后旧菜单因方块实体身份、dropped 或距离失效。仅静态路径推演，未执行双人联机或存档测试。

## 24/45 · 投射物

以 EEntity:87、88、92、94、95 为 5 项新增注册边界。EngenderProjectiles 的追踪区块数依次 16、128、16、16、32，每 tick 发位置速度。ShotTargets 对多部件取父体判阵营。伤害只在服务端发起，沿用原版 Projectile 的发射者 UUID 和 FriendlyDamage，常规筛选排除主人与友军，训练只走既有有效训练目标。下表为固定源码 5972042 与当前调用链的静态对照。

| 上游调用 | 工作区入口与弹道 | 命中、去重与消失 |
|---|---|---|
| EntitySnowman:249、EntityIceGolem:332、EntityAbomniableSnowman:444/457 → EntitySnowballHarmful:54–83 | throwSnow / snowball → FriendlySpecies.launch → HarmfulSnowball，速度 1.6，发射时写 0/1/3、4、8/4 | 排除友军再命中，清无敌帧，thrown 仅一次。移除 FriendlyDamage 的旧雪球重算，撞块或撞实体走原版事件 3 后消失，上限 200 tick |
| EntitySkeleton:677、EntityIllusioner:229 → EntityTippedArrowOther:47–114 | arrow / shoot → launch → FriendlyArrow，速度 1.4，带药箭、流浪者缓慢和原暴击加成 | ceil(速度 × 基础伤害)，药效一次。非英雄首击停止，英雄每个不同父体减 0.5，耗尽或撞块即移除。Struck 存 UUID 防重复，禁止拾取，最多 1200 tick |
| EntityEvoker:700–758 → EntityMagicMissile:66–170 | selectSpell / release → GuidedShot.cast。等级索引 ≥5、距离 ≤36.576，前摇/总时长/冷却 20/40/160，普通 9 发、英雄 18 发 | 20 tick 后追踪，速度因子上限 0.9，丢失重选 100 格内敌人，40 后单弹对锁定目标造成 2 点间接魔法。接近检测与碰撞共用 strike，移除后不再命中 |
| EntityEvoker:403–515 → EntityInvisibleFangsProjectile:66–155 | 近身且高度合适仍走环形尖牙，其余 GuidedShot.cast，因子 0.85。过 2 tick 每刻放一个延迟 5 的 EvokerFangs | 接近距离平方 <0.1 或目标失效即消失，超过 40 tick 的直接碰撞可触发一次近战。两种追踪弹保存目标和年龄，240 tick 截止。尖牙使用原版独立命中，无旧击飞附加 |
| EntityCommandBlockWither:679、EntityWitherStormHead:657 → EntityWitherStormSkull:35–229 | StormSkull.aimed / onHit，惯性 0.95，伤害来自发射者，缺失值 20 | 范围 6/9 一次遍历，直击击杀回复 25，难度减益，2/6 级爆炸排除已处理的活物，400 tick。旧循环重复伤害同一目标已合并。BLOCKED 发射入口 30、32/33 和 25 的凋零致盲云 |
| EntityLlama:340 → EntityLlamaSpitOther:61–89 | spit → launch → LlamaSpit → ShotTargets.impact，速度 2 散布 4 | 仅拦友方羊驼，实体命中取消原版结算，伤害 1，非 Boss 击退 0.75，命中移除，方块交原版 |
| EntityBlaze:462/640、EntityGhast:492/507、EntityEvoker:175/191/1265 → EntitySmallFireballOther / EntityLargeFireballOther | 小/大火球 → VanillaImpacts.fireball。恶魂按攻击力，其他 6/17，驯服方大火球对原版恶魂 1000 | 取消原版重复命中，点燃 10/30 秒。filterBlast 排除直击父体和非敌人，地形受 mobGriefing 约束。骑乘烈焰人横移时每 40 tick 发一枚，伤害按攻击力 ×0.6 |
| EntityShulker:612/675/1020 → EntityShulkerBulletFriendly:108–120 | fire → ShulkerBullet → VanillaImpacts → applyColor，保存锁定 UUID，正面色有 60 tick 友军辅助抽签 | 非锁定实体不结算。敌方基础攻击与染色效果各一次，友方只给增益，不叠加默认飘浮。弹尾烟花待补 |
| EntityWitch:362 → EntityPotionOther:47–194 | shoot → ThrownPotion → VanillaImpacts.splash。范围 4/2/4，距离平方 <16 | 友方仅有益和适合生物类型的治疗。敌方负面或一次 8 点魔法，无原版二次溅射。滞留药剂目前仅走溅射，持续云 BLOCKED 25 |

后四类沿用原版网络 ID，未增加审计表以外的注册项。NeoForge 21.1.268 的 ThrowableProjectile、AbstractHurtingProjectile、ShulkerBullet、LlamaSpit 补丁均在原命中前发出可取消事件。专属箭使用 ArrowRenderer 两种原版材质，飞弹用原版物品外观，隐形尖牙仅显示生成的尖牙。WAITING_RESOURCE 与实机验证仍独立。

### 17–24 工作区交接

- 本轮仅修改工作区，起点 main c69950a。已存在的 01–16 改动保留。代码位于 src/main/java/io/github/mcdia1/engender。注册层 EngenderRegistries、FriendlyEntities、EngenderItems、EngenderBlocks、EngenderProjectiles，逻辑层 entity/EntityPortal、entity/base、entity/ai/GuardGoal、entity/tier2–5、entity/projectile、item、block、combat/FriendlyDamage、progression/FriendlyStat，客户端 client/renderer 与 client/FusionScreen。资源仅 ageofminecraft 的 lang、models/item、blockstates 和 loot_table/blocks。
- 以本轮表格为准，早期章节中标为等 19 的永恒之源和等 24 的普通远程命中已有后续实现。BOUND 表示已绑定注册入口，不能推断完整等价或构建成功。54/69 实体、49/55 蛋、198/198 物品、另 2 方块物品、60 条固定配方。余 15 个实体主责为 25 的 5 项、6 个 Boss、32 的 3 个部件及 34 的 darkball。
- **BLOCKED** 上游未提供现代饰品版本、标签和回调依据。特殊单位与后续专属实体仍未注册，不能验证其实际发射与命中。旧 1.12 快照、库存格式没有直接当作现代组件解码。普通物品模型、声音、动画、原版替代模型和界面外观待资源复核。
- 静态核对源码、公开 1.21.1 映射、NeoForge 21.1.268 补丁和访问转换、登记表、资源路径及 git 差异。没有 Gradle、编译、测试、打包或启动游戏，没有提交、推送。未验证实体追踪与部件 ID、跨维度和重载、物品组件往返、游戏事件顺序、多人菜单及网络同步。按本轮停点在 24 暂停。

## 25/45 · 辅助实体与射线

固定 5972042 EEntity:89–91、93、96。本批依照 entity_batches.tsv 注册五个辅助实体。五处 RenderNullEntity 的画面入口分列如下，95 沿用 24 已有 ID。客户端不负责命中。

| 旧实体及触发 | 当前特效与服务端结算 |
|---|---|
| EntityPortalLightning:100–180，EntityFriendlyCreature:3463 | EntityPortal.tower → EffectRay，塔顶至目标 END_ROD，6 tick 校验后可视闪电、魔法 10 和近战，移除旧即时分支 |
| EntityDisintigrationRay:95–162，EntityEvoker:769–839 | 等级 20、距离 18.288、冷却 360，HAPPY_VILLAGER，5 tick 魔法 20，剩余生命 ≤80 的非 Boss 非友方 Mob 消解 |
| EntityFrostRay:95–151，EntityEvoker:840–909 | 等级 15、距离 18.288、冷却 200，雪球粒子，5 tick 伤害 80，Boss 20，凋零 100 tick |
| dragonphases/EntityAreaEffectCloudOther:215–427、473–516 | FriendlyCloud 同步粒子类型与半径，下沉 0.2，每 20 tick 扫描，超过旧 5 tick 重施间隔，过滤 Boss 和伤害性友伤。装瓶缩半径 0.5。女巫滞留、唤魔者毒雾、风暴头骨接入。药剂沿用四分之一基础时长，避免旧版重复添加同一效果 |
| EntityInvisibleFangsProjectile:108–155 | 24 的 GuidedShot 第 3 tick 起生成原版 EvokerFangs，实际尖牙负责渲染和伤害 |

三种 EffectRay 都是指定目标，不额外调用 BeamHitbox。BeamHitbox 原调用方为风暴头和 Darkness，保留其既有几何判定。零长不触发回调，非零时方块仅首个线段交点，遮挡不截断实体遍历。端点以外含起点背后方块无回调，已加载且可攻击的实体到无限直线距离 ≤ 半径仍回调。目标射线按 UUID 重新验证阵营、世界与存活，失效即终止，不按无限直线误伤旁人。shieldTime 提供方仍 BLOCKED。

EntityManaOrb:120–294、EngenderEventHandler:374–400、BlockMonsterSpawnerSPC:96–110 → ManaOrb。沿用默认开启、最近玩家 16 格和 doMobLoot，按生命值拆分，成年机制类四分之一，生命 ≥100 另给十分之一熵。采集器在 24 格内绑定，超过 20 tick 且 16 格内吸引，碰撞再核对栈和余额，满额解绑，超额剩余保留，6000 tick 到期。拆机只生成两通道余额球，不再通过方块战利品复制余额，保留旧组件读取。原图 WAITING_RESOURCE，饰品适配和配置界面未接，未执行运行验证。

## 26/45 · 友方凋灵

- 5972042 · EEntity:79、EntityWither:93–124/592–608/710–827/884–943/979–1060/1354–1417/1450–1509、EntityWitherSkullOther:45–95。接入注册、属性、蛋、召唤、守卫排除、Boss 条、WITHER(3，盟友静音) 与客户端三头模型。
- 中头按主目标、视线与距离发射，悬停 120→60 每 20 刻追加。左右独立从 32 格候选中选择，各自复核同维度、存活、阵营、视线和距离平方 ≤2000，失效只清该槽。困难闲置危险弹、士气和灵巧冷却、侧头受击延迟独立。无主人可解析、潜行、蓄力或真死清三槽，死时再清冲撞和计时。读档仅恢复剩余时间，不复用数字实体 ID。
- 复用原版 WitherSkull 网络类型，命中时再筛敌，半径 4 去重、凋零烟云，爆炸不重复结算活物。召唤 220 刻、半血护甲/援军、冲撞、英雄 1600→1400、120 刻死亡爆发和基类延迟经验。英雄终结技的上游多伤害源改为一次可归因伤害，保留保护钩子。
- 复用魔像变形快照到 FriendlyMount，接回 EntityEvoker:1167/1722。等级索引上限 299，300 门槛按旧经验公式 threshold(300) 比较，不改等级系统。未实测碰撞、客户端模型、声轨或伤害平衡。

## 27/45 · 友方末影龙主体

- 5972042 · EEntity:69，EntityEnderDragon:156–167/292–298/789–849/1048–1057/1296–1366/1419–1484。使用每刻更新的尺寸，头颈各 2.5、身 5×3.5、尾三段 2、双翼 4×3，随体格缩放。保留 64 帧转向高度历史、俯仰、振翅、骑乘方向、携带水晶回血。原版模型独立绘制。
- NeoForge PartEntity 仅由父体分配连续网络 ID。头 0 原伤，颈 1、身 2、尾 3–5、翼 6–7 均为伤害 /5 + min(伤害,1)，直接打父体走 2。每次 forward 在同一游戏刻按 DamageSource 对象和直接投射物实例去重，唯一 super.hurt 入口，绕过无敌标签走独立直达分支。向外碰撞按受击实体分组，每刻一次推力、每十刻一次头颈咬击，重叠中心限制分母。不同伤害事件仍由常规无敌帧处理。
- 专属注册、生成、部件、伤害、死亡与客户端模型均不实例化原版龙，不绑定 EndDragonFight、不改水晶/龙战历史、不调用传送门生成、不放龙蛋、不手动发原版屠龙进度。原版同族仅用于声音与战利品表查询。保留旧 ID 和携带标志，剧情 ID 变身链不属于本批；模型接缝、多乘客与跨区碰撞未实机验证。

## 28/45 · 末影龙阶段

5972042 · tier5/dragonphases 共 17 个文件。IPhase、PhaseBaseFriendly、PhaseList、PhaseManager 合为 DragonPhase 与主体 enter/updateFlight，保留显式编号。EntityDragonFireballOther、EntityAreaEffectCloudOther 对应 VanillaImpacts 与 FriendlyCloud，射手失效时龙弹销毁，直击区分敌伤友益，半径 1→3 云与一次无地形爆炸。另有以下 11 个阶段。

|旧编号与文件|进入与动作|退出及清理|读档恢复|
|---|---|---|---|
|0 PhaseCircle|初生或攻击结束，绕主人、出生点或敌人盘旋|每 60 刻检查返航、冲刺或扫射|保留轨道角和方向，非法编号回 0|
|1 PhaseFireballAndStrafe|盘旋或受击，64 格内可视累计瞄准 ≥5 且夹角 <10°|发射后、失敌或超时回 0，清瞄准|恢复 Aim 与目标 UUID，失效回 0|
|2 PhaseApproachOwner|召唤物品上方 60 格、512 格龙角召回、盘旋返航|到达上空航点转 3|根据同维主人重算，离线暂停|
|3 PhaseHoveringOverOwner|下降，拦箭|离落点 <3 格清息次转 6|重算主人上方 4 格或栖点|
|4 PhaseTakeoff|四息或扫描超时|离开 10 格或超时回 0|保留计时，重算上升方向|
|5 PhaseBreathing|吼叫结束，第 20 刻限高向下找地，80 刻半径 1→6 云|200 刻后转 6，满四次转 4，退出只撤自身该云|Breaths、PhaseTime 与云 UUID，已过第 20 刻不补发|
|6 PhaseFaceNearestEnemy|落稳或息后扫描|近敌或主人持瓶且有敌，超过 30 刻转 7，200 刻远敌转 8，否则 4|恢复时间、静止期累计受伤|
|7 PhasePreBreathing|扫描锁敌后吼叫|40 刻转 5|不重播入场音|
|8 PhaseRamAttack|盘旋、远敌或受击俯冲|距离平方 <10 或 >25500 进入 10 刻脱离，失敌或超时回 0|恢复目标 UUID 与 RamExit|
|9 PhaseDeath|仅真死，变形还原、复活不进入|有限返航后上升 200 刻，155–195 每 5 刻 1000，终点基类一次 2000 与龙首、鞘翅|DeathTime、DeathFlight、PaidWave、DragonFinale、待发经验，旧尸体禁重发，活体旧 9 回 0|
|10 PhaseIdleHover|末影之眼固定悬停|再用回 0，召回转 2|恢复 Perch|

所有切换清阶段计时、瞄准与俯冲退出计数，静止累计受伤超过 50 转攻击。英雄倒计时 2000→1996 触发空中火球。按 EntityEnderDragon:1193–1248 恢复低血或持瓶主人支援扫射、两路独立 1/120 远攻，变形时分别可替换为 18/36 枚飞弹或尖牙。与上游差异为盘旋航点取代末地节点图，死亡返航不反复写 1 HP，不消耗世界水晶或放蛋。阶段计时、龙息采集、飞行与死亡表现均仅静态追踪。

## 29/45 · Ghasther

- 5972042 · EEntity:72，EntityGhasther:64–80/196–265/326–363/439–488/493–535/575–815/883–965/985–1004。探路间隔 2–6，士气加速度 .075→.15，主人潜行/读书/普通及野生航点、骑乘方向、每 10 刻护主 16 格、视线和 100 格射界。实际损血累计 >20 时切召援，剩余 ≤1/3 改随机火力。反弹大火球保留玩家归因。
- 每个攻击刻处理一次，士气高时推进两次。普通 20，散射 40，连发 40–80 每 10，三连 20/40/60，以上冷却 40。轰炸 21–138 每 3、随机 30–140 每 10，冷却 60。机枪 21–80、召援 40 预警/80 尝试，冷却 80。CATCH 有 40/80 双次散射但不在旧随机池，ENRAGED/FINALE 仅有枚举，无上游行为依据，不编造技能。英雄 1200→1101 范围震荡，首十刻临时驱离，不永久注入 AI 或清空他人无敌帧。死亡 340 刻一次五倍经验。
- BossMusicSource → GHASTHER 4，盟友或死亡静音，高于凋灵/龙 3，低于命令方块凋灵 6。同优先级沿用先到者。BossMusic.onLeave 移除源，tick 跳过异世界和已移除实体，换轨淡出，登出清表并停止两轨。音源、反射弹与多人切换未实测。

## 30/45 · 命令方块凋灵

- 5972042 · EEntity:81，EntityCommandBlockWither:78–123/150–205/234–300/316–520/558–627/664–745/842–852，ItemWitherStormItem:60–82，ESound.commandBlockWitherTheme。召唤物品使用 Invul=1，保留旧存档倒计时，倒数归零只爆发一次。主头在 32 格内每 60 刻按 3/4 身高发射 StormSkull，沿用 24 的命中和 25 的烟云。音乐 COMMAND_BLOCK_WITHER 6 对友敌均生效，离场沿用同一音源清理。
- Growth 保留 300 生命下限，超出有效生命上限的部分用 GrowthHealth 记录，扣除护甲后先消耗，Boss 条合并显示。1000 改尺寸及投射物/骷髅免疫，3000 改追击高度，5000 结束百倍魔法易伤，5250 免疫魔法，6000 开启牵引与吞噬，12250 切换血条颜色。方块检查已加载区、破坏权限与 NeoForge 事件，跳过方块实体，吞噬排除玩家、友军、友方生物、Boss 和末影人。包含旧版命令方块层，原贴图待补。
- 真死走基类，一次命令方块掉落受 doMobLoot 等限制，首个死亡刻通知在线主人和本维玩家，离线不查找替代主人。掉落、通知与延迟经验分别保存状态，旧尸体不补发。转换成功只 discard 父体，不调用 die 或死亡奖励。

|转换路径|静态结果|
|---|---|
|首次达到 Growth ≥12500 或在阈值读档|从 Growth 推导待转换，停止吸收和攻击。未绑定后继时保留原实体、主人和数值，每 40 刻再检查|
|转换中重入或注册缺失|converting 在加入世界前置位，finally 释放。未注册、主人身份未解、创建失败、后继不接受 Growth 或加入失败时均不记成功|
|后继可用|按父 UUID 派生稳定后继 UUID，跨已载维度查重。传递位置、旋转、NoAI、OwnerUUID 和 Growth=12500，回读确认后再加入。成功写入主世界 StormConversions 和 Converted 再移除父体|
|重载旧父体或同一父体再次触发|首个 tick 在 AI、死亡和延迟经验前查凭据，成功记录优先于尝试创建。已加载的同 UUID 实体还需类型和归属匹配，冲突不覆盖。死亡和转换互斥|

**BLOCKED** · 行 82 的 `ageofminecraft:witherstormbosshelpful` 尚未注册。以上是第 30 批的交接端，不能据此推断第 31 批已实现或成功生成过后继。普通重载按实体存档与主世界凭据核对，进程崩溃导致跨文件写入不完整的情况未验证。

### 25–30 工作区交接

本轮基于 main c69950a 和 01–24 的未提交工作。保留 `ageofminecraft`。BOUND 表示注册入口已接，未作构建或运行结论。当前为 63/69 个实体、53/55 个刷怪蛋、198/198 项物品和另 2 种方块物品，60 条融合配方的输入、产物、消耗和时长已静态比对。已登记召唤物品均可定位目标 ID。第 31–33 批依用户指示暂缓。

|范围|本轮新增或改动的文件，Java 名称省略 .java|
|---|---|
|辅助与投射物|entity/effect 下 EffectRay、FriendlyCloud、ManaOrb，entity/EntityPortal，entity/projectile 下 GuidedShot、StormSkull、VanillaImpacts，block/FusionBlockEntity、GuardBlock|
|共用逻辑|entity/base 下 EntityFriendlyCreature、FriendlySpecies、FriendlySpellcaster、FriendlyMount、FriendlyGolem、FlyingBoss、MultipartBoss|
|Boss 及调用|entity/tier5 下 EntityEvoker、EntityWither、EntityEnderDragon、DragonPhase、EntityGhasther，entity/tier6 下 EntityCommandBlockWither、StormConversions，item 下 SummonItem、OrderItem、CarrierItem|
|注册和客户端|registry 下 FriendlyEntities、EngenderProjectiles，client/renderer 下 FriendlyRenderers、SpeciesRenderers、FriendlyWitherModel、FriendlyDragonRenderer、CommandWitherRenderer|
|资源和审计|en_us.json、zh_cn.json、上述四个 Boss 的刷怪蛋模型、c 的 bosses、minecraft 的 undead 标签、mob_spawner_spc 方块掉落表、audit/entity_coverage.tsv、audit/item_batches.tsv、CHECKPOINT.md、MIGRATION_REPORT.md|

静态复核包含分批登记表、目标/所有权、存档、模型入口、原版 1.21.1 映射、NeoForge 21.1.268 补丁与源码、已跟踪和未跟踪文件的差异。未运行 Gradle、编译、测试、打包或游戏，未提交或推送。原资源和音频仍为 WAITING_RESOURCE，旧药剂转换、饰品和护盾接口仍缺依据。首追、服务端伤害事件顺序、跨维度、多人重载、模型和混音均未实测。下一批仅记录入口 EEntity:82，按用户要求在 30 暂停。

## 31/45 · 凋灵风暴成长

- 5972042 · EEntity:82，EntityWitherStorm:281–287、309–319、349–386、744–755、974–1068、1091–1112、1208–1235、1638–1648。命令方块凋灵沿用第 30 批凭据和稳定 UUID，改为直接创建已注册类型。移交 12500、归属、位置和 NoAI，成功加入后才注销父体。手动生成也遵守 12500 下限。共用 StormBoss 保留超过平台上限的生命。
- Growth 是吸收累计量。完整体 9×32、护甲 24/20，每刻恢复 2。NoCommandBlock 分离体 12×12、Growth 固定 12500、最大生命 1000、护甲 20/10，每刻恢复 1。完整体每 1000 刻且 ≥300000 时分裂，或 ≥50000 且有效爆炸伤害乘 5 后 >5000 时分裂，成功后扣 12500。雷暴从 ≥250000 开始，主世界按 100 刻续期。高阶段拒绝低于 20 的普通伤害。各自独立判定。

|Growth|49999|50000|50001|249999|250000|250001|
|---|---|---|---|---|---|---|
|旧 getPhase 严格大于|Destroyer|Destroyer|Devourer|Devourer|Devourer|ThunderStorm|
|BossTheme.storm 大于等于，优先级 6|STORM|STORM_2|STORM_2|STORM_2|STORM_3|STORM_3|

同一值在表中有两个含义，音乐从不参与成长计算。仅静态比对，未验证大额生命、分裂、跨维度转移及音轨。

## 32/45 · 凋灵风暴吸收

- 对照 EntityWitherStorm 769–955。StormIntake 按每刻加入 floor(Growth/100) 个二十分之一采样，余数累积，稳定成长 12500、50000、250000、300000 每 20 刻分别尝试 125、500、2500、3000 次，再按 1/2 抽取。每刻最多 512 次，超额计 droppedSamples，超过 1024000 后限流。仅已载入世界边界内的表面可破坏方块，通过生物破坏与单块事件，保护方块实体。液体移除，实体化时不加成长。
- 128 格落块贴身 +3/治疗 2，交叠敌人受 5 窒息伤害。256 格物品和箭在扩 4 格内分别 +1+数量、+1，等额治疗。排除凋零下界之星和友方箭。零距离使用安全归一化。每 60 刻驱离合格生物，避免反复插入逃跑目标。
- UUID 有序去重，最多 4096 个候选、每刻复核 512 个，满页继续扫描。大群下牵引频率降低，移动中的候选可能延至下一轮。处理时核对已加载、存活、类型及范围，先移除后结算。失效/清队列计 expired，处理量与积压见 StormIntake.toString。死亡、卸载、读档、禁用和断核均不重放旧预算或奖励。仅静态核算，实际吞吐未测。

## 33/45 · 凋灵风暴战斗

- 32/33 交接。EEntity 84–86 三种独立 ID 由 StormParts 依附本体重建，9/6/12 格，三头、五臂和两吞噬触手。EntityWitherStorm 974–1053 的两套局部坐标和 HP 阈值见 CORE、SEVERED、THRESHOLD。完整体达到 50000 才有吞噬触手，断核体只用前八槽。父体存各槽 HP、头部冷却和死亡时在场槽位 DeathParts，禁用部件单独召唤、存盘和战利品。
- 对照 Head 552–664、Tentacle 90/441、Devourer 107/425。三头近距平方 <512 每 10 刻咬击，60 刻骷髅弹用本体归属和大范围爆炸。头部扩 4 格且距离 ≤10 的可吞生物按 1+整数最大生命+整数身高平方+整数宽度平方结算，先移除后入账。保守排除 Boss、友方、末影人和部件，聚集半径上限 128。上游注释掉的头部射线未启用。Head 489–502 的末影人反击与 EntityEnderman 293–301 的拆取接到本体，保留已携带或无法解码的旧方块。触手可见且距离平方 <2916，按旧随机节奏打击主目标与扩 3/6 格区域。旧版多次调用依赖受伤无敌帧，现同一风暴同刻按目标取近战最高值 50/75/150 一次，弹体与落块仍独立。部件有效命中限 50，转交 30%，破坏扣 1000/100/200。
- 1247–1470 的死亡分离表见 DETACH，第 80/100/110/150/180/200/300 刻逐步清理。只在已载空位释放黑曜石，按剩余 Growth 发 XP 与掉落，永久星和 64 个一组的黑曜石受掉落规则控制。只清理 256 格内 SourceStorm 匹配的分裂体，避免误删另一只风暴。无强载票据，部件离场解除双向引用，父体移除释放所有槽、计量队列和血条。当前借用可见原版模型，专属造型留 39。运行时实体卸载顺序、死亡重载和同刻命中待验证。

## 34/45 · Darkness 投射物

- EEntity 97、EntityDarkProjectile 39–296。Type/Chase 兼读并保存双方 UUID、弹龄、耐久。射手消失、死亡、禁用、主人离线或异维度时销毁，不推定为野生。目标丢失后每 20 刻从本维已载生物重选最近有效敌人。重合只衰减，类型 0/1 的半径 7/11 脉冲每偶数刻结算，超过 300/600 后终爆；类型 2 耐久 5，超过 1200 或命中即爆。打碎走独立强度 10 非破坏爆炸。
- BeamHitbox 新增闭线段投影与端帽，类型 2 每刻比较首个轮廓方块和目标脚点在线段上的最近点（距离 ≤2），选择较近的命中位置，零段只查点。相较旧 noClip + 偶数刻 collided，减少高速穿透。0/1 仍穿墙，原光束的无限直线规则不变。范围按 AABB 扩张、距离衰减，玩家乘 0.05。仅攻击有效敌方生物，保护创造、旁观与同队成员，原来源允许攻击创造的行为未沿用。
- DarkDamage 与 damage_type/标签先标记 recentlyHit，直扣致死显式进入 die，其余按 VOID/ERASURE 再伤害。常规爆炸走原版 MOB 规则，独立于特殊伤害筛选。首次追踪、遮挡、死亡事件顺序与联机表现未经运行验证。

## 35/45 · Darkness 主体

- EEntity 83，EntityDarkness 109–346、615–734、878–945、1061–1100、1204–1513。复用 MultipartBoss 八部件，Tier7 排除低阶指令。800 血，头部伤害先减 5，其余再乘 0.25，低于 2 无效，按两次命中间隔乘 0.1–1。保留 infinity 名称下限、结晶治疗和毁坏反伤。试炼 0 严格低于 280 进入 1，300 刻每刻 +2，上限 800，随后进入 2。致死且未触发复活才进入 3。负 phase 归零，旧 dragonHealth/dragonPhase/dragonMove 兼读，集结、招式时钟、语音位和已发经验波次保存。重载重建路线，不持有旧实体。
- 招式 0/1/2/3/5 分别巡航、射线、混合弹、俯冲、连发，按 60/200 刻门槛切换。BeamHitbox 的零长无回调，实体沿无限直线，首个轮廓方块只触发非破坏爆炸，不截断实体。按偶数刻直扣与普通伤害各 1/2，非玩家清无敌帧。第 1/200 死亡刻分别按死亡前阶段发 9/10，Said 独立去重，155–200 每五刻 960，终结 2400。音乐 phase 0 为 DARKNESS，正值为 MAX，死亡立即释放，同级先登记者优先，7 高于风暴 6、Ghasther 4、龙与凋灵 3。
- 已接原 en_US 中 115 条可用键。BLOCKED 为 hardmode 和伤害反作弊等缺文案分支，不发送裸键。未沿用旧 setDead 拦截和强载机制。部件以同步朝向重建，路线跳过未载区块。重载、音乐抢占、字幕强制队列和战斗手感仅静态复核。

## 36/45 · 普通模型

- [51 个模型目录文件](audit/model_sources.tsv)含 ICappedModel 接口。[实体与烘焙对照](audit/model_bindings.tsv)逐项列出旧渲染入口、变体、父类次序和本地烘焙层。FriendlyRenderers.layers 将 FriendlyLayers 的六足 Creeder、冰傀儡/巨型雪人、冰霜末影爬行者注册到 RegisterLayerDefinitions，保留 64×32、128×128、64×32 的 UV、关节和镜像。其余普通实体复用 ModelLayers 的烘焙几何，SpeciesModel 读友方同步值。僵尸村民职业已接首追，切换时重选模型。
- ModelParrot 177–191 的 SITTING 入口是潜行，狼只有愤怒、行走和甩水，豹猫只赋值 0/1/2，不触发状态 3。幼体判断行包含披风分支，不能一律当作头身缩放。鸡牛猪羊使用原版幼体路径，其余按年龄缩放并调整头部，羊驼分轴，兔耳、鼻和跳跃随动。另补节肢、蠹虫、末影螨、烈焰棒及双臂动作。部分比例与运动用现代骨骼近似，未实机比较。
- RenderMagmaGolem 与 RenderPrisonSpider 分别走铁傀儡和父类蜘蛛，未按文件名强行使用孤立模型。缺少原纹理的模型暂沿用族系贴图，WAITING_RESOURCE。39/40 的专属模型仅登记。

## 37/45 · 附加渲染层

- [37 个 Layer 文件](audit/render_layers.tsv)对应 [各实体旧 addLayer 次序](audit/model_bindings.tsv)。FriendlyRenderer 先绘本体，再由 FriendlyAttachments 依次处理骨骼覆盖与盔甲、条件物、头饰、双手或书、插箭、披风、凝胶、发光，外接原版鞘翅与已有鞍、羊毛、蘑菇。盔甲复用材质、纹饰和附魔，持方块取实际同步值。铁傀儡复用 variant 计时 100 刻，持花动画与图层同时受幻象门控。
- 四种幻象按上游 Bat→Blaze、Blaze→Vex、Creeper→Pig、IronGolem→Villager 逐次重选模型及皮肤，失效回普通模型。镜像额外绘三次，每个偏移单独 push/pop。普通变换成对，新增持物等分支用 finally 还原。半透明凝胶、眼部与能量纹理分别交由 entityTranslucent、eyes、energySwirl 管理混合与深度，未改全局深度掩码。传送门以全亮柱和旋转透明面表现。
- 上游 CreeperGlow 与 GhastEyes 绘制为空，不虚构额外效果。专属眼图、皮肤、披风、冠饰和传送门叠图 WAITING_RESOURCE，缺图用公共遮罩或方块几何。另核对 RenderIceGolem 与 RenderAbomniableSnowman 的内嵌同名层，可见即画南瓜，缩放 0.55。风暴/Darkness 专属层留 39/40。矩阵、遮挡及资源加载仅静态复核。

## 38/45 · 龙与凋灵渲染

- MultipartBoss 首次定位和跨 32 格跳变重置上一坐标，BossPart.center(partial) 用前后位置与实际包围盒半高。FriendlyDragonRenderer 以躯干 2 为原点，依次连接颈头 1→0、尾 3→4→5，翼 6/7 用各自中心控制倾角。攻击吐息、咆哮、冲撞张颌，受伤叠色，死亡 200 刻切换溶解和贴花，活体龙眼走全亮通道。多通道共用同一插值时刻，未更改伤害盒。
- FriendlyWitherModel 取三个独立目标与各自头部碰撞中心，插值偏航跨 ±180° 归一，目标缺失或重合退回本体朝向。核查 220 刻蓄力、装甲、缩身、受伤和死亡。命令方块凋灵重建 64×64 肋骨、脊柱和三头，按 ModelCommandBlockWitherBody 的种子 1660 烘焙附着块。1000 首层、5000 换肤和扩大、5250 下层、6000 隐藏命令方块并开启牵引束、8000 小触手、12250 反向大层，12500 转换交接。
- ModelGhasther 的两侧脸、顶部标记、九条子触须按 64×32、1660 种子重建。攻击切换贴图，9 倍缩放仅一次，出生 81 刻位移和读书触须独立。缺少原版模组贴图时沿用原版恶魂、凋灵、黑曜石和信标光束。小触手为分段近似，裁剪、贴图适配、死亡透明度和攻击点视觉对齐未实机验收。

<a id="batch-31-38"></a>

### 31–38 工作区文件与复核结论

目标仓 main c69950a，固定对照 Mrbt0907/The-Engender-Mod 5972042a900176ce118993269e047df818faf03a。注册身份为 ageofminecraft。下表 Java 路径相对 `src/main/java/io/github/mcdia1/engender`，资源相对 `src/main/resources`。第 30 批转换阻塞已由本轮的类型注册解除。

| 范围 | 文件 |
|---|---|
| 注册和指令 | registry/FriendlyEntities.java、EngenderProjectiles.java，item/OrderItem.java |
| 公共实体 | entity/BeamHitbox.java，entity/base/EntityFriendlyCreature.java、FriendlySpecies.java、MultipartBoss.java |
| 风暴 | entity/tier6/EntityCommandBlockWither.java、EntityWitherStorm.java、StormBoss.java、StormIntake.java、StormPart.java、StormParts.java，entity/projectile/StormSkull.java |
| Darkness | entity/cameos/darkness/EntityDarkProjectile.java、DarkDamage.java、EntityDarkness.java |
| 同步和交互 | entity/tier3/EntityZombie.java，entity/tier4/EntityEnderman.java，entity/tier5/EntityEnderDragon.java、EntityIronGolem.java |
| 公共客户端 | client/renderer/FriendlyRenderer.java、FriendlyRenderers.java、FriendlyLayers.java、FriendlyAttachments.java、SpeciesModel.java、SpeciesRenderers.java、PortalRenderer.java |
| Boss 客户端 | client/renderer/FriendlyDragonRenderer.java、FriendlyWitherModel.java、CommandWitherRenderer.java、StormPartRenderer.java |
| 语言与模型 | assets/ageofminecraft/lang 下 en_us.json、zh_cn.json，models/item 下 darkness_spawn_egg.json、witherstormbosshelpful_spawn_egg.json |
| 数据 | data/ageofminecraft/damage_type 下 void.json、erasure.json，data/minecraft/tags/damage_type 下 bypasses_armor.json、bypasses_enchantments.json、bypasses_resistance.json、bypasses_shield.json，data/c/tags/entity_type/bosses.json、data/minecraft/tags/entity_type/undead.json |
| 文档 | docs/CHECKPOINT.md、MIGRATION_REPORT.md，docs/audit 下 entity_coverage.tsv、model_sources.tsv、model_bindings.tsv、render_layers.tsv。复核 item_batches.tsv，原有 198 项均已绑定 |

- 静态对照了前后工作区状态、已跟踪与未跟踪文件的空白差异。实体注册集合与 07 分配表 69 项一致，55 个刷怪蛋的颜色、跟踪距离、模型和中英文名称已核对。项目内导入和召唤目标可定位，资源目录 270 个 JSON 可解析。客户端渲染目录的 pushPose 与 popPose 数量成对，公共实体没有引入客户端渲染类。
- **差异与复核入口** · StormIntake 对单刻采样和候选处理分别限流，StormParts 同刻近战只结算最高一次。未申请强载票据，卸载时释放引用并清空在途吸收。暗弹类型 2 采用线段扫掠，光束仍按旧无限直线。保留 115 个英文台词键，未提供中文版台词。缺原文的分支为 BLOCKED，见 35。部分贴图、披风和附加件为 WAITING_RESOURCE，补件后从 FriendlyLayers、FriendlyAttachments、PortalRenderer 和 CommandWitherRenderer 复核。
- 仅静态检查。未运行 Gradle、编译、测试、打包或游戏，未提交、未推送。未验证 API 编译兼容、服务端性能、多人追踪与掉落、切歌、资源烘焙及画面对齐。停在 38，未开始 39–45。

## 39/45 · 凋灵风暴渲染

按 5972042 的 RenderWitherStorm*、LayerWitherStormBody / TractorBeam、ModelWitherStorm*，StormMeshes 在层加载时构建 46 + 16 + 36 + 11 + 11 个方盒，Body 按 seed 1660 取 UV。StormRenderer 逐帧只选完整核与外壳或断核残块，读同步 growth，在 >50000、>250000 叠加平移，≥300000 脉动。StormPartRenderer 缓存关节，分开绘制头、普通臂和吞噬臂，按年龄、开口状态覆盖活动角度。无逐帧建模、资源查找或部件集合构建。

静态追踪 StormParts 的布局替换、阈值 discard 与父体清理。客户端靠移除包收尾，切换瞬间可能有网络延迟。包围盒额外覆盖缩放半径及头光柱，距离预算 2048 加半径，实际仍受实体追踪、视距与远裁面限制。未挂接的 Eyes/TDOverlay 不补注册。原贴图未提供，回退黑曜石。点唱机姿势、巨型边界、残块 UV 和多人切阶段需实机复查。

## 40/45 · Darkness 与特效

[逐文件表](audit/render_coverage.tsv)覆盖 5972042 的 renders 目录 99 个源文件。FriendlyDragonRenderer 复用龙骨架，对齐 Darkness 的反向朝向、八部件、眼层、伤害及消散。客户端每 10 tick 更新已追踪的末影水晶，攻击用同步 moveSet、focusId 和头端点插值，失去目标立即停绘。激光、眼和弹体全亮，普通表皮用场景光，透明弹体按半径和视角绘制。复用烘焙体和数组，矩阵由 finally 恢复，无直接 GL 状态修改。DarkProjectileRenderer 缺图回退末影珍珠，蓄力用 portal 精灵，弹尾及死亡用原版粒子。

仅五个 NoopRenderer，分别为 FriendlyCloud.tick 的四种云粒子、EffectRay 的闪电 END_ROD / 解离 HAPPY_VILLAGER / 霜冻 ITEM_SNOWBALL，以及 GuidedShot 在不可见弹道生成的 EvokerFangs。旧层未挂接的记录独列，不把替代模型算作还原。原版需看多目标遮挡、断线、死亡及光柱侧裁，Sodium 复查批渲染、透明排序与区块边界，Iris 复查阴影通道、全亮、能量滚动及后续实体颜色泄漏，均未运行。

## 41/45 · 资源总账

见 [资源清单](RESOURCE_MANIFEST.md)和 [850 项对账](audit/resource_status.tsv)。两种语言、两份动画元数据、三个谓词入口、133 个配方共迁移 140，替代 218，排除 10，等待 482。保持 ageofminecraft 和旧拼写。只转换结构数据、可核对的文本及资源引用，未移入外部美术、音频。BLOCKED 包括缺少可用素材和旧数据尚无可靠转换的部分。未执行资源加载或配方验证。

## 42/45 · 声音与对话

逐行核对 [声音注册](audit/sound_status.tsv)。78 个现代注册，68 个匹配旧 sounds.json，10 个无定义，反向 battleStart、sansTalk 未注册。三处 chaosguardiantheme 引用在上游也缺文件。没有获准的音频输入，不安装虚假声音定义。BossMusic 先过滤缺定义及零权重，再按优先级竞争，保留一次交叉淡化，仅放行自身轨道。切世界先清理，暂停不推进，登出停止。需实测外部资源包重载及时序。

按 EntityFriendlyCreature.onDeath 接回英雄和首领死亡通知，服务端成功死亡后发送，保留最后机会短路。DialogueQueue 强制消息清队并重置，普通消息排队，暂停不推进，客户端卸载清理。对照 EntityDarkness.say，现有英语 115 键覆盖出生、闲置、战斗、血线、集结、转阶段与死亡。旧 6、11–24、hardmode 等缺台词或缺触发证据，BLOCKED，未造对白。

## 43/45 · 附魔药水与生成

EEnchant、enchantments/* 对照 7 份数据定义及 WeaponEnchantments。crusher 对构装 10/级、其它 .5/级，disruption 末影 3.5/级，conviction 灾厄 3/级，三者进入伤害互斥组。disintigration 亡灵 6 否则 1，neglection 取消后续无敌帧，superweapon 风暴 25000 否则 50，obliteration 按高加宽引爆。结算在非玩家非首领死亡后检查，排除可取消死亡和二次爆炸递归。待测各实体自定义减伤、经验发放时序及宝藏附魔获取渠道。

EEffect、PotionEngender、PotionBleeding 和 EngenderEventHandler 对照破甲每级 -2、流血 400 右移、免疫与消耗。旧流血修饰器注册量为 0，覆盖方法按修饰器量计算，未额外减速。三种破甲药水 3600/9600/1800 II，粗制加黏土球、普通加红石或荧石粉。图标待资源。

EEntity 的鱿鱼和守卫者 IN_WATER 两处。SKY、HELL 收敛到 the_end、nether_wastes，末影螨 20×1–4、潜影贝 1×1、烈焰人 20×1–4、凋灵骷髅 10×1–4。ESpawner 14 项按原权重进 NeoForge monster_room_mobs，7 原版加 7 友方，不覆盖其余条目。仅核静态路径，BiomeModifier、标签和数据包均未运行加载。

## 44/45 · 界面事件与指令

沿用 FusionMenu 与 FusionScreen，融合机检查实例、维度、距离、死亡和旁观状态。ItemEngenderStatChecker → OrderItem / StatusMenu / StatusScreen，沿用活体可读范围，无可写槽位，逐 tick 检查手持、距离、实体和世界，整数拆两段同步，装备取已追踪实体。旧饰品槽和专属 GUI 图待补。两个 FriendlyTrigger 按 player 和 entity 谓词匹配。转换只在野生变更归属时触发，召唤只在整组加入成功后逐个触发，读档、回滚及重连不重发。旧 SPAWN_MOB 缺直接调用和内置监听，保留数据包接口。14 个进度转换，旧 make_command_staff 父级对应实际文件 make_chaos_staff，等级按 custom_data.Rank。资源总账更新为迁移 154、替代 218、排除 10、等待 468。

TeamCommand 保留 destroyteam only/wild/not/all 和玩家当前维度已加载集合。只删自己按 UUID 比较，其余三个分支需要 2 级权限，避免原 0 级越权。EngenderConfig 接消息、音乐、流血、复杀蛋、魔力与距离、升级上限与系数、自然转换、命中音、英雄物品、强载。WorldEvents 处理目标、掉落物、受击、经验、遇水、原版龙与 Darkness。自然替换默认关，仅限自然首 tick，加入成功才移除旧实体。龙蛋按物品追加，保留首杀历史。旧宝箱 main 池权重、缺失资源、部分未消费配置、跨服配置一致性和多模组目标优先级仍需核对。

MobTickets 按 MobChunkLoader 的 9 个调用类对照，用自身 UUID 和所在维度申请 5×5 ticking 票，越界增减、同中心复用。移除、死亡、停服、维度卸载释放，主人登出及切维释放关联实体和风暴子件，不清归属。启动校验移除本控制器旧实体票，等实体自然加载再申请。专服需复查网络断开、负坐标、子件重叠、重启和峰值区块数。

## 45/45 · 全量静态交接

以 main b50a92c 和上游 5972042 为准。[静态交接](STATIC_HANDOFF.md)与 [1,844 项清单](audit/handoff.tsv)覆盖 69 实体、55 蛋、17 AI、198 物品、2 方块、2 方块物品、51 模型目录文件、99 渲染文件、850 资源及 501 条旧档与同步操作。分类合计 792 项有主要实现、524 项部分、485 项阻塞、43 项排除。此计数混合多个审计维度，不作为可玩比例。旧档的 17 条阻塞与资源的 468 条等待分开跟进。

对照 NexudiumServer 和 MAC cc6e470 的 FileUtil 第 45–96 行，确认 engender/nexudium.dat 与 engender/nexudium.dat.bak，现代数据 data/ageofminecraft_nexudium.dat 优先，旧文件仅在现代数据缺失时读取。上游的备份时机是成功读取主文件后，现实现不改写旧文件。

本轮只做静态复核。455 份 JSON 检查语法和重复键，255 项物品模型齐备，60 组融合和 55 个蛋的表内字段一致，未发现本地 Java 导入路径缺失、公共类引用客户端或饰品库。没有运行 Gradle、编译、测试、打包或游戏，未提交或推送。源码、数据和文档见 [改动清单](audit/changes_39_45.tsv)。后续验证按交接风险表执行。

## 第 46 批 · 资源收尾的工作区状态

切换到第 47 批时，资源与对应源码已有本地改动。保留这些改动，快照素材授权范围仅限图片。第 46 批未完成逐项核销，第 45 批的 468 条等待记录不代表当前实际缺失数量。本批未新增音频或修改资源账。

## 第 47 批 · 兼容性收尾

在已有工作区上改动 31 份 Java 源码。见[文件清单](audit/changes_47.tsv)和[兼容性报告](COMPATIBILITY_REPORT.md)。继续使用 ageofminecraft，目标和上游固定版本不变。

- 统一 UUID 数组、字符串和成对 long 的读取。未解析的归属保留到下次保存。队伍目录发生变化时向在线玩家广播，未变化时只向登录者发送。实体初始追踪和后续更新使用原版元数据与装备同步。
- 恢复友军基类、变形、学习书、药水云、末影人携带方块、村民交易及背包、融合机和承载器的已确认旧数据路径。未知格式按各入口保留或拒绝导入，未进行全世界版本转换。具体支持范围及损失风险见本批报告。
- [501 条旧操作](audit/storage_status.tsv)中 385 条有主要实现、83 条部分实现、8 条阻塞、25 条排除。原 17 条阻塞中 16 条有对应实现，1 条未接入。另有 8 条旧投射物操作因缺少世界加载 ID 证据，由部分实现改列阻塞。已同步[交接表](audit/handoff.tsv)的 storage 行。
- [53 个同步字段](audit/sync_fields.tsv)覆盖默认值、序列化器及重载来源。静态核对 174 份主源码，未见所查旧 API 的活动调用或公共类直接导入客户端及饰品库。源码静态检索无法证明能编译或运行。未执行 Gradle、编译、测试、打包或游戏，未提交或推送。

## 第 48 批 · 首次全量主源码编译与打包

在第 47 批工作区接续。Temurin JDK 21 和 Gradle 9.2.1 完成 clean compileJava，清除三个客户端订阅类的 6 条移除警告，再次干净编译并执行 jar。保留 49 处普通弃用提示，明细和归档核对见[构建记录](BUILD_REPORT.md)。

交付源码、资源、声音映射及 dist 中的开发包与校验值。未提供独立音频，未从上游复制声音。此前的资源核销和旧档阻塞仍保留。未执行测试，未启动 Minecraft。
