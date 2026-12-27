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
| ReflectionUtil、Forge ReflectionHelper、Baubles | 详见下方 01/45 静态核对。基类字段替代已写入，实际调用与运行验证待相应实体、物品批次 |

新增的 JUnit Jupiter 5.11.4 属于测试依赖，采用 EPL 2.0。ModDevGradle 将原版和 NeoForge 类路径提供给 test 源集。测试只用普通 JUnit，不启动模组加载器或 Minecraft。

## 01/45 · A2 反射与饰品依赖（静态核对）

按[固定源码根目录](https://github.com/Mrbt0907/The-Engender-Mod/tree/5972042a900176ce118993269e047df818faf03a/src/main/java/net/minecraft/AgeOfMinecraft)复查[外部调用](audit/external.tsv)、[导入](audit/imports.tsv)、[事件](audit/events.tsv)及[物品](audit/items.tsv)。以下行号均指该提交。五类共 6 写 2 读 MAC、4 写 Forge。另查直接反射，五类没有额外成员访问。范围外的 dragonphases/PhaseList:30–44 在 createPhase 时用 getConstructor/newInstance 调用公开的 (EntityEnderDragon) 构造器，失败抛 Error，留待龙阶段用类型化工厂处理。

[MAC 2.5 ReflectionUtil](https://github.com/Mrbt0907/Minecraft-Adventures-Core/blob/cc6e470bac91a76fd1677b10a67526db1dc1cad4/src/main/java/net/endermanofdoom/mac/util/ReflectionUtil.java) 先检查实例类型，再按双名找字段。找字段异常可外抛，无法开启 Field.modifiers 或实际访问异常时可能跳过写入、读取返回 null，旧 boolean 拆箱会抛 NPE。Java 21 不复刻该机制。下表的失败影响包括漏迁移的后果。

### 基类与战斗

[1.21.1 LivingEntity 映射](https://mappings.dev/1.21.1/net/minecraft/world/entity/LivingEntity.html)与 [NeoForge 21.1.268 userdev](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-userdev.jar) 内 LivingEntity.java.patch 对照如下。

* R 为 EntityLivingBase.recentlyHit（field_70718_bc）写 100。对应 lastHurtByPlayerTime，掉落事件取其是否大于零，普通经验掉落还受游戏规则等条件限制。setLastHurtByPlayer 会涉及玩家身份，不能用主人覆盖原记录。刷新窗口不保证掉落，也不修改 invulnerableTime，不以 hurt 返回成功为前提。
* D 为 EntityLivingBase.dead（field_70729_aU）读 boolean。die 有死亡事件取消及 dead 防重入判断。血量归零、移除、死亡标志是不同条件，单看 isDeadOrDying 或死亡事件不能还原原分支。
* 两字段均 protected，任意目标可为其他生物。用[默认位置 AT](../src/main/resources/META-INF/accesstransformer.cfg)仅公开这两项，集中到 [EngenderCombat](../src/main/java/io/github/mcdia1/engender/combat/EngenderCombat.java)。下表方法均指该类。写入限定逻辑服务端，非生物跳过写入且不进入死亡提示。尚无实体调用方，AT 生效待验证。

| 旧类、方法、行 | 时机与对象 | 成员与替代接口 | 失败影响 |
|---|---|---|---|
| EntityFriendlyCreature.attackEntityAsMob:3049 | 同队假血试打和禁友伤返回之后，解除休息后，群攻、暴击清无敌帧及 3238 主伤害前，对目标写 | R → markRecentlyHit(entity) | 主伤害致死时可能缺少近期命中掉落及经验条件 |
| 同类 attackEntityAsMob:3404 | 攻击、直接扣血或显式 onDeath、扣 0.25 能量后，开消息、非野生且目标失活时读 | D → isInactiveBeforeDeathFlag(entity) | 错判会漏掉或重复按最大生命记战斗学习及向主人发击杀消息 |
| 同类 inflictEngenderMobDamage:3563 | 敌对或同队友方且攻击者有假血，伤害倍率计算后，暴击清无敌帧、多部件或普通伤害前写目标 | R → markRecentlyHit(entity) | 特殊伤害击杀的掉落及经验条件可能丢失 |
| 同类 inflictEngenderMobDamage:3626 | 无敌目标补扣血及必要的 onDeath 后，无敌帧递减、Boss 对普通目标清零、学习及微量扣血后，开消息且非野生时读 | D → isInactiveBeforeDeathFlag(entity) 且 getHealth() ≤ 0 | 遗漏额外血量条件会误报，标志错判影响最大生命学习和 killmessage |
| EngenderEventHandler.onMobHitEvent:322 | LivingHurtEvent 排除前置取消分支后，true source 是有在线可解析主人的友方时，对**攻击者**写，随后攻击者承受主人来源的 1 点伤害 | R → markRecentlyHit(attacker)，后续在 LivingIncomingDamageEvent 对照原时序接入 playerAttack(owner) | 写到 victim 会改变双方归属条件，漏掉后续 hurt 会丢失独立受伤链 |
| EntityDarkness.onEntityCollision:684 | 偶数 tick 排除自身和旁观者，非玩家每四 tick 爆炸并在偶数 tick 清无敌帧。生物写后按 phase > 1 直扣 2 或 1，再施加 ERASURE 2 或 VOID 1 | R → markRecentlyHit(entity) | 直扣或后续伤害致死前缺少命中窗口 |
| EntityDarkProjectile.attackEntities:218 | 服务端偶数 tick 的范围攻击或终爆，筛存活、非旁观、非射手队友，清无敌帧后对生物写，先扣正 absoluteDamage 再普通伤害，二者均乘距离因子，玩家再乘 0.05 | R → markRecentlyHit(target) | 范围击杀可能缺少掉落及经验条件，不能延至普通伤害后 |

两处 D 仅在旧标志为 false 时触发额外学习和消息，不负责执行死亡或掉落。EntityFriendlyCreature:4615–4629 的 isWild 仅判断主人 UUID 缺失，getOwner 按世界查玩家，可能为空。后续保留 UUID，消息与主人伤害须检查实际玩家，不能由 R 推定主人。事件嵌套伤害源已变为玩家。NeoForge 事件接入时仍需核对取消及减伤顺序。已实现的 BeamHitbox、DarkProjectileMotion 不承担伤害结算，本批未改。

### 专用状态

| 旧类、方法、行 | 时机、成员与方向 | 替代接口与状态 | 失败影响 |
|---|---|---|---|
| EngenderEventHandler.onLivingEvent:234 | LivingUpdateEvent，服务端原版龙、dragonEgg 开启、管理器存在且已首杀，写 DragonFightManager.previouslyKilled（field_186118_l）为 false，随后按配置广播 | EntityTickEvent.Post 检查 [EndDragonFight.hasPreviouslyKilledDragon()](https://mappings.dev/1.21.1/net/minecraft/world/level/dimension/end/EndDragonFight.html)。私有标志无公开写口，重置与仅补蛋的差异 BLOCKED，留龙战核对 | 复杀可能无蛋，写失败仍广播会误报。setDragonKilled 不是重置接口，直接清历史还会影响首杀判定 |
| EntityEvoker.performSpecialAttack:271 | 64 格扩展盒内逐个存活敌方，落雷前对目标运行时类的 int shieldTime 写 0 | BLOCKED，待提供方公开清盾接口 | 该目标可能保留护盾，雷击照常 |
| EntityEvoker.AIDisintigrationRaySpell.castSpell:814 | 服务端存活攻击目标，fireRay 前写 shieldTime = 0 | BLOCKED，同上 | 解离射线仍发射，可能未破盾 |
| EntityEvoker.AIFrostRaySpell.castSpell:885 | 服务端存活攻击目标，fireCone 前写 shieldTime = 0 | BLOCKED，同上 | 冰锥仍发射，可能未破盾 |
| EntityEvoker.AILightningBoltSpell.castSpell:956 | 服务端存活攻击目标，英雄且特殊计时 ≤ 0 转群攻，否则 fireLightning，分支前写 shieldTime = 0 | BLOCKED，同上 | 单雷或群攻继续，目标可能未破盾 |

四处 findField(...).setInt 均吞掉 Exception。固定树只有这四处提及 shieldTime，缺少声明类、单位和提供方版本，不能映射到原版盾牌冷却或无敌帧。未为这些缺口添加占位接口。

### ItemManaCollector 与 Baubles

对照 [Azanor/Baubles 5df3d46](https://github.com/Azanor/Baubles/tree/5df3d468afed5ebba1d5df983221e90ff2a9a9b3/src/main/java/baubles)（build.gradle 标为 1.12-1.5.2，未验证旧用户 jar）。ItemManaCollector:29–67 采用 Optional.Interface，但直接实现 IBauble，getBaubleType 返回 TRINKET。api/BaubleType.java 允许 0 项链、1/2 戒指、3 腰带、4 头、5 身体、6 护符中任一槽，每栈一件。common/container/SlotBauble 的 putStack 比较新旧栈，事件未屏蔽且发生变化时先卸旧再装新，取空也可触发卸下。onEquipped / onUnequipped 只播末地传送门框架填充音，音量 0.75，音高分别 1.9 / 2.0，不清储量或主动解绑球。

| EItem:328–330 | type 与通道 | ItemManaCollector:185–286 容量（默认、meta 1–9） |
|---|---|---|
| mana_collector | 0，只收 mana | 1000、1500、3000、5000、10000、35000、75000、125000、250000、1000000 |
| entropy_collector | 1，只收 entropy | 20、40、80、150、400、750、1000、2000、5000、10000 |
| infinite_well_spring | 2，两通道独立 | 各 Integer.MAX_VALUE，显示 Infinite |

1. common/event/EventHandlerEntity.playerTick:85–96 在 END 按槽调用 onWornTick。普通库存 onUpdate:119–122 也转入同一逻辑，忽略 itemSlot 与 isSelected。无手动模式开关，漏掉库存入口会使未佩戴时失效。
2. onWornTick:69–117 仅服务端非旁观玩家，扫描包围盒外扩 24 格，按球的 getEntropy 选择通道，未满才覆盖 magnet 栈和 closestPlayer。type 2 在绑定阶段无条件覆盖。多栈或多人以最后一次合格赋值为准，无最近者排序。
3. EntityManaOrb.onUpdate:120–181 在服务端球龄 > 20 tick、距离 ≤ 16 时复核容量并吸引，复核失败释放。栈失效、玩家为空或距离 > 24 也释放。onCollideWithPlayer:247–294 仅绑定玩家碰撞时在服务端结算正值，复查通道，装得下则充入并移除球，超量则按余量扣球、写满并解绑，余球可换目标。旧 increaseHolding 先做 int 加法再截上限，接近整数上限有溢出风险。
4. ItemManaCollector:43–51、125–173 的 percent 仅用于 0/1 型显示。空、至少 1、达到 25%、50%、75% 分别为 0、0.25、0.5、0.75、1。储量为栈上 mana / entropy 整数，缺失读零。

目标接入点为 Item.inventoryTick 和独立可选适配器共享的服务端逻辑。Curios 版本、槽标签与回调映射 **BLOCKED**，不可直接套用旧槽号。本批只核查槽位，未注册物品、球或饰品适配。静态复查 src、build.gradle、gradle.properties 与模组元数据，公共类无 Baubles / Curios 类型、签名或初始化引用，无强制饰品依赖。未验证运行时加载。

### 44 · 龙战回调补充

按旧 EngenderEventHandler.onLivingEvent 的 dragonEgg 分支，WorldEvents 只在原版龙死亡动画第 1 tick 且 hasPreviouslyKilledDragon 为真时追加蛋物品。保留首次击杀历史，没有写私有字段。该替代与旧版清历史后在出口生成方块存在位置、经验及其他模组兼容差异，完全等价仍 BLOCKED。需验证复杀掉落一次与首次击杀没有重复。
