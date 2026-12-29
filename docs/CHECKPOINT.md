# Checkpoint

**当前工作区版本为 0.8.5-indev.9。** 重新核查龙之进化 1.21 分支。友军混沌守卫使用独立模型、DE 守卫贴图与分阶段翼姿，保留原生飞行和八部位碰撞。移除强化凋灵，保留四段轰炸。混沌水晶破碎 60 秒后自动重生并恢复大招，50 格内累计 120 秒补满生命和护盾。已接入上传的水晶和火球动画。JDK 21 干净构建、两套依赖环境各 55 项测试及离线模型校验通过。未启动游戏。详见[上游对照、存档迁移与手测清单](GUARDIAN_REWORK.md)。

**0.8.5-indev.8 历史记录。** 友军混沌守卫接入龙之进化原 Boss 的飞行、动画、八部位碰撞、渲染、护盾血条、掩护射击和末段弹幕。保留友军索敌与主人 UUID，蓄力时保护主人和守卫，新增只影响敌人的引力井、穿透激光、强化凋灵与四段轰炸。护盾水晶破碎状态持久化，成功召回后修复。JDK 21 干净构建通过，两组离线测试各 49 项通过，已打包。未启动游戏。详见[新版行为与手测说明](GUARDIAN_BOSS.md)。

**0.8.5-indev.7 历史记录。** 按 GuardianFollowPlayer.md 更新友军混沌守卫。每 20 刻刷新玩家中心，24 点盘旋，近距掩护射击和 DE 普通池五种攻击，蓄力前接近中心上方 48 格。主人与攻击目标分离，保留驻守、召回及水晶恢复。启用遵守生物破坏规则与方块保护的冲撞，调整俯冲骨架和护盾遮罩。两套依赖环境各 43 项离线测试通过，已打包。未启动游戏，详见[飞行、选招与手测说明](GUARDIAN_FLIGHT.md)。

**0.8.5-indev.6 历史记录。** 末影龙更新飞行、音效、冲撞与部位判定。末影龙和友军混沌守卫在同维度主人 20 格内使用投影水晶恢复。按[混沌守卫专项](CHAOS_GUARDIAN_INTEGRATION.md)增加军团破盾支援、独立六阶友军、两步融合、指挥、护盾和技能，保留上传的四张物品贴图。已完成 JDK 21 编译、打包和两套依赖类路径各 34 项离线测试。未启动游戏，CG-01 至 CG-06 的实机验收待完成。详见[版本说明与手测清单](CHAOS_GUARDIAN_BUILD.md)。

**0.8.5-indev.5 历史记录。** 修正普通凋灵、末影龙、鸡和蜘蛛的骑乘交互、操控和座位。按[龙之进化方案](DRACONIC_EVOLUTION_COMPATIBILITY.md)接入 01–05 项，含可选依赖、战斗保护、两条条件配方、融合机 FE/OP 辅助和僵尸、骷髅装备试点。JDK 21 离线编译与打包通过，两组测试类路径各 27 项通过。未启动游戏。见[本版交付说明与手测项目](RIDING_AND_DRACONIC.md)。

**0.8.5-indev.4 历史记录。** 修正普通凋灵 F3+B 子碰撞箱的历史坐标与姿态，恢复进化期胸前命令方块，将黑色躯干和触手固定在同一骨架上。JDK 21 离线编译、打包、插值和几何核对通过。未启动游戏，详见[本版修复说明](WITHER_FIXES.md)。

**0.8.5-indev.3 历史记录。** 已修正凋灵、命令方块凋灵、凋灵风暴和末影龙的模型挂点与贴图使用，成体风暴及分裂体在离地 35–65 格间随机选取目标并平滑升降。中英文各 935 键。JDK 21 离线编译、打包和静态核对通过。客户端与服务端需同步更新，未启动游戏。见[本版说明与手测项目](BOSS_FIXES.md)。

**第二次编译与打包记录为 0.8.5-indev.2。** 见[交付说明](SECOND_BUILD.md)和[声音事件表](audit/sounds_49.tsv)。修正忽视附魔的双标签列表，适配上传音频，补充实体音效、模型及存档兼容处理。主源码编译与归档核对通过，游戏内验证由用户手动完成。以下为历史记录。

**第 48 批历史记录，主源码编译和开发包打包通过。** [开发版 JAR](../dist/Engender_Mod-0.8.5-indev.jar) · [SHA-256](../dist/Engender_Mod-0.8.5-indev.jar.sha256) · [构建记录](BUILD_REPORT.md)。未启动 Minecraft，未运行测试。

- 上游 The-Engender-Mod 的 main 固定为 5972042a900176ce118993269e047df818faf03a。参考的 MAC 2.5 快照为 cc6e470bac91a76fd1677b10a67526db1dc1cad4，未分发旧库。授权已由委托方确认，具体衍生实现许可条件待补。
- 目标仓库 mcdia1/Summoner1.21.1，main。已验证源码提交 cd09543f92d6df158c42a94b8247cf70398af4c4。文档检查点可用 git log -1 -- docs/CHECKPOINT.md 定位。
- 历史流程曾分批推送与编译。01–08 仅改工作区并静态核对，不运行 Gradle、编译、测试、打包或游戏，不提交、不推送。原始资源等待上传，WAITING_RESOURCE。
- A0 静态审计完成。A1 与 A2 已写入部分 COMPILE_PASS。六批源码为 3625609 队伍索引与持久化、e339556 分页同步、f5780c2 旧队伍文件导入与测试类路径、4f58688 对话与翻译、8bd4c1b 音乐和 cd09543 向量几何。详见[对应关系与差异](MIGRATION_REPORT.md)。
- 历史验证执行 `./gradlew clean compileJava test --max-workers=4 --console=plain --stacktrace`，退出 0，21 项单元测试通过。使用 JDK 21.0.13.1，Gradle 9.2.1，NeoForge 21.1.268。该记录不覆盖当前未提交工作，[构建报告](BUILD_REPORT.md)记录首次失败与修复。
- 01/45 · A2 反射与饰品依赖，基于干净的 main c69950a，仅静态复核。[依赖报告](DEPENDENCY_REPORT.md)已覆盖五类 12 处字段访问及 ItemManaCollector。新增 EngenderCombat 与两条 AT，未接入实体、未运行 Gradle、编译、测试、打包或游戏。上方 21 项为历史结果。
- A2 整体仍为 IN_PROGRESS。BLOCKED 为 Evoker 护盾提供方、龙战历史重置等价性和 Curios 槽位适配。战斗接入时区分攻击者与受害者、主人 UUID 与在线玩家。
- 02/45 · A3 归属与持久化，保留 01/45 未提交改动。抽象 EntityFriendlyCreature 已接入 Nexudium 队长索引、OwnerData 读写和原版首次追踪同步。主人离线、异维度或队伍缺失时保留 UUID。无法确认身份的旧记录保留原键，见[归属路径](MIGRATION_REPORT.md#owner-persistence)。仅静态检查，未运行 Gradle、编译、测试、打包或游戏。
- 02 结束时 A3 为 IN_PROGRESS。首个普通生物选 EntityChicken，仍需实测首次追踪、离线存档、重连和跨维度重载。
- 历史审计的 69 项状态保留原值，当前工作区进度见下文。对话、Boss 主题、向量工具等尚需相应实体调用。完整玩法、客户端渲染、声音、联机、旧世界升级及 Iris/Sodium 均未运行验证。
- 03/45 · 已写入 FriendlyProgress、FriendlyStat 和基类属性、成长、同步与读档。默认配置按固定快照，经验样例及旧力量修正缺口见迁移报告。仅静态复核。
- 04/45 · 已接入普通伤害、关系判定、冷却、训练、复活和一次性死亡结算。三规则矩阵见迁移报告。召唤物品经验开关留 19 接调用方，外部反物质来源 BLOCKED。
- 05/45 · 通用 Goal、目标过滤和退出路径已写入，专属任务按 [17 项对照](AI_MIGRATION.md) 分批承接。未运行 AI。
- 06/45 · 已接入 chickenhelpful、同种幼体刷怪蛋、骑乘、产蛋、英雄投蛋与基础渲染。骑士配对等待 zombiehelpful。召唤物品和专属层留后续批次。仅静态追踪。
- 07/45 · 已抽取动物工厂和客户端模型绑定。[分配表](audit/entity_batches.tsv)锁定 69 个唯一 ID 和 55 个蛋。08 对应 EEntity 行 31、32、34、36。
- 08/45 · 已接入 cowhelpful、mushroomcowhelpful、pighelpful、sheephelpful。逐项属性、交互、移动、AI、存档和渲染见[迁移报告](MIGRATION_REPORT.md#tier-one-land)。与 06 合计 5 个实体、5 个刷怪蛋、5 个基础渲染入口，其余 64 个实体未在本轮注册。

## 历史停点 · 08/45

按本次指示只做 03–08，累计到第 08 批暂停。目标 main c69950a，保留 01、02 的工作区改动。03–08 仅静态复核，未获编译或运行结论。

- **BLOCKED** 旧力量修正 FLEEING_SPEED_MODIFIER 的具体定义、外部反物质伤害映射。保留已知规则，不猜参数。骑士及雷击转换分别需 10 的 zombiehelpful 与 15 的 pigzombiehelpful。19 接入召唤物品经验调用。原始声音与专属外观仍待资源交付。
- 如补齐依赖，续做点依次为 FriendlyStat.initialize / setBonus、EntityFriendlyCreature.die、EntityChicken.mobInteract、EntityPig.thunderHit。构建、双人联机、旧档和实际画面均未验证。
- **下一入口仅记录** 第 09 批，对照分配表 EEntity 行 35、40 的 rabbithelpful、villagerhelpful。未进入该批。

## 09–16 工作区记录

- 09/45 · Tier 1–2 其余基础生物，接入 Rabbit、Villager。静态核对和待办见迁移报告同批记录。
- 10/45 · Tier 2–3 近战，接入 Silverfish、Endermite、Wolf、Spider、Zombie、PolarBear。静态核对和待办见迁移报告同批记录。
- 11/45 · Tier 2–3 远程，接入 Llama、Snowman、Skeleton。静态核对和待办见迁移报告同批记录。
- 12/45 · Tier 1–3 收尾，接入 Ocelot、Creeper、Slime、MagmaCube、PrisonSlime。静态核对和待办见迁移报告同批记录。
- 13/45 · 水生与两栖，接入 Squid、Guardian、ElderGuardian。静态核对和待办见迁移报告同批记录。
- 14/45 · 普通飞行生物，接入 Bat、Parrot、Vex、Blaze、Ghast。静态核对和待办见迁移报告同批记录。
- 15/45 · Tier 4 特殊能力，接入 CaveSpider、Creeder、Enderman、IceSpider、IcyEnderCreeper、PigZombie、PrisonSpider、Shulker、Vindicator、Witch。静态核对和待办见迁移报告同批记录。
- 16/45 · Tier 5 精英生物，接入 AbomniableSnowman、Eversource、Evoker、Giant、IceGolem、Illusioner、IronGolem、MagmaGolem、PrisonGolem。静态核对和待办见迁移报告同批记录。

## 历史停点 · 16/45

- 本次只处理 09–16。目标 main c69950a，固定上游 5972042，Minecraft 1.21.1、NeoForge 21.1.x、Java 21、ageofminecraft。原 01–08 未提交改动保留。09–16 新接入 43 个，累计 48 / 69 个实体注册、48 / 55 个蛋，48 个基础渲染入口。历史审计表保留原值。
- 已回接 06 的小鸡骑士、08 的猪雷击和 09 的村民雷击。09–16 的源码包括 entity/tier1–tier5、entity/base、entity/ai、combat/FriendlyDamage、registry/FriendlyEntities 和 client/renderer。资源增量为 43 个蛋模型、双语键和水下呼吸标签。
- **IN_PROGRESS** 每个 ID 的复核和缺口见 [迁移报告](MIGRATION_REPORT.md) 09–16 表格。**BLOCKED** 包括村民旧物品和旧交易转换、旧数字方块、永恒之源产物、专属投射物、射线、shieldTime、尚未注册的 Boss 变形与召唤。原始模型和声音仍为 WAITING_RESOURCE。
- 只做源码与差异核对。没有运行 Gradle、编译、测试、打包、启动游戏、提交或推送。联机追踪、跨维度、旧档往返、伤害时序、交易、动画和掉落均待实际验证，不能沿用历史构建结论。
- **下次入口仅记录** 17/45「普通实体收尾」，见 [分配表](audit/entity_batches.tsv) 的 EEntity 行 80，ageofminecraft:portal。本次没有进入 17 或注册该实体。

## 17–24 工作区记录

- 17/45 · 普通实体收尾。详见迁移报告同批记录。
- 18/45 · 物品与刷怪蛋。详见迁移报告同批记录。
- 19/45 · 召唤与控制。详见迁移报告同批记录。
- 20/45 · 法力与特殊物品。详见迁移报告同批记录。
- 21/45 · 方块与方块实体。详见迁移报告同批记录。
- 22/45 · 融合配方。详见迁移报告同批记录。
- 23/45 · 融合菜单与结算。详见迁移报告同批记录。
- 24/45 · 投射物。详见迁移报告同批记录。

## 历史停点 · 24/45

- main c69950a，固定上游 5972042。保留 01–16 工作区内容。目标 Minecraft 1.21.1、NeoForge 21.1.x、Java 21、ageofminecraft。
- [69 项核销](audit/entity_coverage.tsv)累计 54 个实体注册，含 49 个带刷怪蛋实体和 5 个专属投射物。6 个蛋依赖各自的 Boss。原分配与配色见 [entity_batches](audit/entity_batches.tsv)。
- [198 项物品](audit/item_batches.tsv)均有注册，4 个召唤等待目标类型，另外两方块物品已接。融合机三槽、[60 条配方](audit/fusion_recipes.tsv)、服务端菜单和客户端界面已接，beacon_spc 保持停用。
- **IN_PROGRESS / BLOCKED** 17 的旅行闪电、20 的法力球、21 拆机返球、24 的持续药云与射线等依赖 25。饰品兼容证据、旧档物品转换、Boss 调用、原资源及实机验证仍缺。恢复位置见迁移报告各批及末尾交接。
- 只做静态复查，未运行 Gradle、编译、测试、打包或游戏，未提交或推送。**下一批入口仅记录** 25/45「辅助实体与射线」，EEntity 行 89、90、91、93、96。本轮在第 24 批暂停。

## 25–30 工作区记录

- 25/45 · 辅助实体与射线。详见迁移报告同批记录。
- 26/45 · 友方凋灵。详见迁移报告同批记录。
- 27/45 · 友方末影龙主体。详见迁移报告同批记录。
- 28/45 · 末影龙阶段。详见迁移报告同批记录。
- 29/45 · Ghasther。详见迁移报告同批记录。
- 30/45 · 命令方块凋灵。详见迁移报告同批记录。

### 历史停点 · 30/45

- 目标 Minecraft 1.21.1、NeoForge 21.1.x、Java 21，保留 ageofminecraft。主仓 main c69950a，对照 Mrbt0907/The-Engender-Mod 5972042。保留 01–24 已有的未提交改动。
- [实体核销表](audit/entity_coverage.tsv)现有 63/69 实体、53/55 刷怪蛋已绑定。新增 5 个辅助 ID 和 4 个 Boss。第 28 批复用龙主体，阶段转移和恢复见[迁移报告](MIGRATION_REPORT.md)。[物品表](audit/item_batches.tsv)中 198 项均有入口，4 个原待绑定召唤目标已接。
- **BLOCKED** · 第 30 批可进入 Growth ≥12500 待转换状态。第 31 批实体尚未注册，保留原体、不再吸收、不以死亡代替转换。下次获准后从 EEntity 行 82「凋灵风暴成长」和 EntityCommandBlockWither.transform 交接，核对 Growth、主人、NoAI、跨维度查重与成功凭据。31–33 本轮暂缓。
- 仅静态复查，未运行 Gradle、编译、测试、打包或游戏，未提交或推送。原资源、护盾和饰品依赖仍待补。首追、碰撞、重载及音乐释放均未运行验证。

## 31–38 工作区记录

- 31/45 · 凋灵风暴成长。详见迁移报告同批记录。
- 32/45 · 凋灵风暴吸收。详见迁移报告同批记录。
- 33/45 · 凋灵风暴战斗。详见迁移报告同批记录。
- 34/45 · Darkness 投射物。详见迁移报告同批记录。
- 35/45 · Darkness 主体。详见迁移报告同批记录。
- 36/45 · 普通模型。详见迁移报告同批记录。
- 37/45 · 附加渲染层。详见迁移报告同批记录。
- 38/45 · 龙与凋灵渲染。详见迁移报告同批记录。

### 历史停点 · 38/45

- Minecraft 1.21.1、NeoForge 21.1.x、Java 21，保留 ageofminecraft。目标 main c69950a，上游 5972042。继承 01–30 的未提交工作，工作区状态由 394 项变为 417 项，原状态条目均保留。
- 31–33 已接命令方块凋灵转换、成长、吸收预算、三种战斗部件和解体。34–35 已接暗弹、Darkness 阶段与台词、特殊伤害和音乐。36–38 已接普通网格、附加层、龙和凋灵部件插值、Ghasther 与命令方块凋灵外观。
- [实体表](audit/entity_coverage.tsv)为 69/69 个 ID、55/55 个蛋 BOUND，仅表示已绑定入口。[模型来源](audit/model_sources.tsv) 51 项，[实体烘焙入口](audit/model_bindings.tsv) 58 项，[附加层](audit/render_layers.tsv) 37 项。详见[本轮文件清单与差异](MIGRATION_REPORT.md#batch-31-38)。
- **BLOCKED** · 第 35 批反作弊和 hardmode 的旧台词缺原文。补齐语言键后从 EntityDarkness.speak 接回。**WAITING_RESOURCE** · 专属皮肤、遮罩和披风缺原图，部分用原版族系贴图或几何代用。未验证高负载、重载结算、跟踪同步、音轨和客户端画面。
- 本轮未运行 Gradle、编译、测试、打包或游戏，未提交、未推送。下次获准后进入 **39/45 凋灵风暴渲染**，从 EntityWitherStorm、StormParts 的成长与可见槽位、FriendlyRenderers 和 StormPartRenderer 核对阶段模型、巨型缩放、触手动画和远距裁剪。

## 39–45 · 工作区静态移植（基于 b50a92c）

- 39/45 · 凋灵风暴渲染。详见迁移报告同批记录。
- 40/45 · Darkness 与特效。详见迁移报告同批记录。
- 41/45 · 资源总账。详见迁移报告同批记录。
- 42/45 · 声音与对话。详见迁移报告同批记录。
- 43/45 · 附魔药水与生成。详见迁移报告同批记录。
- 44/45 · 界面事件与指令。详见迁移报告同批记录。
- 45/45 · 全量静态交接。详见迁移报告同批记录。

### 历史停点 · 45/45

- 第 39–45 批在本地工作区暂停。资源 154 迁移、218 替代、10 排除、468 等待。501 条旧档与同步操作仍有 17 条 BLOCKED。当时统计见 [静态交接](STATIC_HANDOFF.md)。
- 续做先看 [资源缺口](audit/resource_status.tsv)、[未映射字段](audit/storage_status.tsv)及 [声音事件](audit/sound_status.tsv)。优先处理旧档保护、数据加载与专服生命周期。构建、测试及推送仍待另行安排。

### 历史停点 · 47

- 目标仍为 Minecraft 1.21.1、NeoForge 21.1.x、Java 21 和 ageofminecraft。以 main b50a92c 工作区及上游 5972042 为准，保留 39–46 批的本地改动。第 46 批已处理的图片与数据文件留在原处，未据第 45 批的 468 条等待数推断现存缺口。
- 第 47 批复核 501 条旧操作，385 IMPLEMENTED、83 PARTIAL、8 BLOCKED、25 EXCLUDED。新增 53 项现代同步槽位清单。复核范围包括主人与队伍、变形、容器、承载器、效果云、实体状态及旧 API。交接表只更新 storage 分类。
- 阻塞集中在 EntityLlamaSpitOther 和 EntityEvokerFangOther，需有顶层 id 和归属字段的旧区块实体记录或可靠注册证据。旧机器 Mana 的高位已经丢失。未解析的融合机物品列表尚不能保证拆机后保留。
- [兼容性报告](COMPATIBILITY_REPORT.md)列出读写边界、同步时机与剩余风险。仅静态检查，未运行 Gradle、编译、测试、打包或游戏，未提交或推送。停在本批。

### 历史停点 · 48

- 已用 Temurin JDK 21 对 174 份主源码执行干净编译，更新三处客户端事件订阅。Gradle jar 成功，逐一核对 229 个编译类和 787 份资源。
- 本次交付包含已有图片、数据和 54 个原版声音事件映射。工作区没有独立音频。第 46 批资源账尚未核销，[兼容性报告](COMPATIBILITY_REPORT.md)仍有 8 条旧投射物操作阻塞。未运行客户端、服务端或单元测试。
